package service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonSyntaxException;
import exceptions.CocheException;
import jakarta.xml.bind.JAXBException;
import model.Coche;
import model.Concesionario;
import model.Equipamiento;
import utils.JAXBuilt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Clase encargada de gestionar la base de datos XML del concesionario y realizar
 * las operaciones de consulta, modificación, importación, exportación e informes.
 */
public class GestorConcesionario {

    // Mantengo el concesionario cargado mientras el programa está en marcha.
    private Concesionario c;
    private Path ruta;
    private Gson gson;

    /**
     * Construye el gestor asociándolo al fichero XML de la base de datos y cargando su contenido.
     *
     * @param ruta Ruta al fichero XML de la base de datos.
     * @throws CocheException Si ocurre un error al leer el fichero XML inicial.
     */
    public GestorConcesionario(Path ruta) throws CocheException {
        this.ruta = ruta;
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        // Cargo los datos guardados al iniciar el gestor.
        actuConcesionario();
    }

    /**
     * Carga en memoria el estado actual del fichero XML mediante JAXBuilt.
     *
     * @throws CocheException Si falla la lectura o el parseo del fichero XML.
     */
    private void actuConcesionario() throws CocheException {
        // Si el XML no existe, empiezo con un concesionario vacío.
        try {
            if (Files.exists(this.ruta)) {
                c = JAXBuilt.cargarXML(this.ruta.toFile());
            } else {
                c = new Concesionario();
                escribir();
            }
            if (c.getListaCoches() == null) {
                c.setListaCoches(new ArrayList<>());
            }
        } catch (JAXBException e) {
            throw new CocheException("Fallo al leer el archivo XML: " + e.getMessage());
        }
    }

    /**
     * Persiste en el fichero XML toda la información del concesionario en memoria.
     *
     * @throws CocheException Si no se puede escribir en el fichero XML.
     */
    private void escribir() throws CocheException {
        // Guardo en XML los cambios hechos en memoria.
        try {
            JAXBuilt.guardarXML(c, this.ruta.toFile());
            actuConcesionario();
        } catch (JAXBException e) {
            throw new CocheException("No se ha podido escribir el fichero XML: " + e.getMessage());
        }
    }

    /**
     * Calcula el siguiente identificador numérico disponible para un coche nuevo.
     *
     * @return El ID máximo actual más uno (1 si la lista está vacía).
     */
    private int obtenerSiguienteId() {
        int maxId = 0;
        for (Coche coche : c.getListaCoches()) {
            if (coche.getId() > maxId) {
                maxId = coche.getId();
            }
        }
        return maxId + 1;
    }

    /**
     * Comprueba si ya existe un coche con la misma matrícula en el concesionario.
     *
     * @param coche Coche a comprobar.
     * @return -1 si la matrícula está duplicada, 0 si está disponible.
     */
    private int comprobarRepetidos(Coche coche) {
        for (Coche actual : c.getListaCoches()) {
            if (actual.getMatricula().equalsIgnoreCase(coche.getMatricula())) {
                return -1;
            }
        }
        return 0;
    }

    /**
     * Busca un coche por su matrícula.
     *
     * @param matricula Matrícula a buscar.
     * @return El objeto Coche si existe, o null si no se encuentra.
     */
    public Coche buscarMatricula(String matricula) {
        for (Coche coche : c.getListaCoches()) {
            if (coche.getMatricula().equalsIgnoreCase(matricula.trim())) {
                return coche;
            }
        }
        return null;
    }

    /**
     * Devuelve la lista actual de coches en memoria.
     *
     * @return Lista de coches del concesionario.
     */
    public List<Coche> getListaCoches() {
        return c.getListaCoches();
    }

    /**
     * Inserta un coche nuevo comprobando que su matrícula no esté repetida
     * y persiste los cambios en el XML.
     *
     * @param coche Coche a insertar.
     * @throws CocheException Si la matrícula ya existe o falla la escritura XML.
     */
    public void insertar(Coche coche) throws CocheException {
        // Compruebo la matrícula y asigno los valores necesarios antes de guardar.
        if (comprobarRepetidos(coche) == -1) {
            throw new CocheException("Matrícula repetida (" + coche.getMatricula() + "), no se ha podido insertar.");
        }
        if (coche.getId() <= 0) {
            coche.setId(obtenerSiguienteId());
        }
        if (coche.getExtras() == null) {
            coche.setExtras(new ArrayList<>());
        }
        c.getListaCoches().add(coche);
        escribir();
    }

    /**
     * Lee un fichero CSV, añade únicamente los coches cuya matrícula no exista
     * en la base de datos y guarda el resultado en el XML.
     *
     * @param rutaCsv Ruta al fichero CSV de origen.
     * @return Número de coches nuevos importados.
     * @throws CocheException Si no se encuentra el fichero CSV o hay error de lectura/escritura.
     */
    public int insertarDesdeCSV(Path rutaCsv) throws CocheException {
        // Importo del CSV solo los coches que todavía no están registrados.
        String separadorGeneral = ";";
        String separadorExtra = "\\|";
        int importados = 0;

        try (BufferedReader reader = Files.newBufferedReader(rutaCsv, StandardCharsets.UTF_8)) {
            reader.readLine(); // Descartamos la cabecera
            String linea;

            while ((linea = reader.readLine()) != null) {
                if (linea.isBlank()) {
                    continue;
                }

                String[] valores = linea.split(separadorGeneral);
                if (valores.length < 3) {
                    continue;
                }

                String matricula = valores[0].trim().toUpperCase();

                // Solo añadimos si la matrícula no existe ya
                if (buscarMatricula(matricula) == null) {
                    String marca = valores[1].trim();
                    String modelo = valores[2].trim();
                    List<Equipamiento> equipamientos = new ArrayList<>();

                    if (valores.length > 3 && !valores[3].isBlank()) {
                        for (String s : valores[3].split(separadorExtra)) {
                            if (!s.isBlank()) {
                                equipamientos.add(new Equipamiento(s.trim()));
                            }
                        }
                    }

                    Coche c1 = new Coche(matricula, obtenerSiguienteId(), marca, modelo, equipamientos);
                    c.getListaCoches().add(c1);
                    importados++;
                }
            }

            if (importados > 0) {
                escribir();
            }
            return importados;

        } catch (NoSuchFileException e) {
            throw new CocheException("No se ha podido encontrar el archivo CSV: " + rutaCsv);
        } catch (IOException e) {
            throw new CocheException("Error al leer el archivo CSV: " + e.getMessage());
        }
    }

    /**
     * Ordena la lista de coches por matrícula según el alfabeto español
     * y persiste el orden en el fichero XML.
     *
     * @throws CocheException Si falla la escritura en el XML.
     */
    public void ordenarPorMatricula() throws CocheException {
        // Ordeno los coches por matrícula y guardo el resultado.
        Collator collator = Collator.getInstance(Locale.forLanguageTag("es-ES"));
        collator.setStrength(Collator.PRIMARY);
        c.getListaCoches().sort((c1, c2) -> collator.compare(c1.getMatricula(), c2.getMatricula()));
        escribir();
    }

    /**
     * Elimina un coche buscando por su matrícula y guarda los cambios en el XML.
     *
     * @param matricula Matrícula del coche a borrar.
     * @throws CocheException Si la matrícula no existe o falla el guardado XML.
     */
    public void borrar(String matricula) throws CocheException {
        // Busco el coche por matrícula y lo elimino si existe.
        Coche coche = buscarMatricula(matricula);

        if (coche != null) {
            c.getListaCoches().remove(coche);
            escribir();
        } else {
            throw new CocheException("Matrícula no encontrada: " + matricula);
        }
    }

    /**
     * Modifica marca, modelo y extras de un coche existente sin alterar su matrícula
     * y persiste los cambios en el XML.
     *
     * @param matricula Matrícula del coche a modificar.
     * @param marca     Nueva marca.
     * @param modelo    Nuevo modelo.
     * @param extras    Nueva lista de equipamiento.
     * @throws CocheException Si la matrícula no existe o falla el guardado XML.
     */
    public void modificarCoche(String matricula, String marca, String modelo, List<Equipamiento> extras) throws CocheException {
        // Modifico los datos del coche sin cambiar su matrícula.
        Coche coche = buscarMatricula(matricula);

        if (coche != null) {
            coche.setMarca(marca.trim());
            coche.setModelo(modelo.trim());
            coche.setExtras(extras != null ? extras : new ArrayList<>());
            escribir();
        } else {
            throw new CocheException("Matrícula no encontrada: " + matricula);
        }
    }

    /**
     * Exporta toda la base de datos (el concesionario completo) a un fichero JSON.
     *
     * @param rutaDestino Ruta del fichero JSON de salida.
     * @throws CocheException Si ocurre un error al escribir el fichero.
     */
    public void exportarBBDDJSON(Path rutaDestino) throws CocheException {
        // Exporto todo el concesionario a un fichero JSON.
        String json = gson.toJson(c);

        try {
            Files.writeString(rutaDestino, json, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new CocheException("No se ha podido exportar la BBDD a JSON: " + e.getMessage());
        }
    }

    /**
     * Busca un coche por matrícula y lo exporta individualmente a un fichero JSON.
     *
     * @param matricula   Matrícula del coche a exportar.
     * @param rutaDestino Ruta del fichero JSON de salida.
     * @throws CocheException Si no se encuentra el coche o falla la escritura.
     */
    public void exportarCocheJSON(String matricula, Path rutaDestino) throws CocheException {
        // Exporto a JSON únicamente el coche encontrado por matrícula.
        Coche coche = buscarMatricula(matricula);

        if (coche != null) {
            String json = gson.toJson(coche);
            try {
                Files.writeString(rutaDestino, json, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            } catch (IOException e) {
                throw new CocheException("No se ha podido exportar el coche a JSON: " + e.getMessage());
            }
        } else {
            throw new CocheException("No se ha encontrado el coche con matrícula: " + matricula);
        }
    }

    /**
     * Importa un concesionario completo desde un fichero JSON, reemplazando
     * la base de datos en memoria y sobrescribiendo el fichero XML.
     *
     * @param rutaOrigen Ruta al fichero JSON del concesionario.
     * @throws CocheException Si el fichero no existe, el JSON no es válido o falla el XML.
     */
    public void importarDesdeJSON(Path rutaOrigen) throws CocheException {
        // Cargo el concesionario del JSON y reemplazo los datos actuales.
        try (Reader r = Files.newBufferedReader(rutaOrigen, StandardCharsets.UTF_8)) {
            Concesionario importado = gson.fromJson(r, Concesionario.class);
            if (importado == null || importado.getListaCoches() == null) {
                throw new CocheException("El fichero JSON no contiene una estructura de concesionario válida.");
            }
            c = importado;
            escribir();
        } catch (NoSuchFileException e) {
            throw new CocheException("No se encuentra el fichero JSON: " + rutaOrigen);
        } catch (JsonSyntaxException | JsonIOException e) {
            throw new CocheException("El formato del fichero JSON no es válido: " + e.getMessage());
        } catch (IOException e) {
            throw new CocheException("No se ha podido importar el concesionario desde JSON: " + e.getMessage());
        }
    }

    /**
     * Importa un único coche desde un fichero JSON y lo inserta en la base de datos
     * controlando que su matrícula no esté duplicada.
     *
     * @param rutaOrigen Ruta al fichero JSON del coche.
     * @throws CocheException Si el fichero no existe, la matrícula está duplicada o el JSON es inválido.
     */
    public void importarCocheDesdeJSON(Path rutaOrigen) throws CocheException {
        // Leo un coche del JSON y lo añado a la base de datos.
        try (Reader r = Files.newBufferedReader(rutaOrigen, StandardCharsets.UTF_8)) {
            Coche coche = gson.fromJson(r, Coche.class);
            if (coche == null || coche.getMatricula() == null || coche.getMatricula().isBlank()) {
                throw new CocheException("El fichero JSON no contiene un coche válido.");
            }
            coche.setId(obtenerSiguienteId());
            insertar(coche);
        } catch (NoSuchFileException e) {
            throw new CocheException("No se encuentra el fichero JSON del coche: " + rutaOrigen);
        } catch (JsonSyntaxException | JsonIOException e) {
            throw new CocheException("El formato del fichero JSON del coche no es válido: " + e.getMessage());
        } catch (IOException e) {
            throw new CocheException("No se ha podido importar el coche desde JSON: " + e.getMessage());
        }
    }

    /**
     * Genera el fichero de texto resumen con el total de coches, el listado
     * agrupado por marca y el equipamiento más repetido.
     *
     * @param rutaInforme Ruta de salida para el informe de texto.
     * @throws CocheException Si ocurre un error al escribir el fichero.
     */
    public void crearResumen(Path rutaInforme) throws CocheException {
        // Cuento los coches y agrupo sus marcas y extras para formar el informe.
        int numeroDeCoches = c.getListaCoches().size();

        Map<String, List<Coche>> grupoMarca = new HashMap<>();
        for (Coche coche : c.getListaCoches()) {
            grupoMarca.computeIfAbsent(coche.getMarca(), k -> new ArrayList<>()).add(coche);
        }

        Map<String, Integer> numEquipamiento = new HashMap<>();
        for (Coche co : c.getListaCoches()) {
            if (co.getExtras() != null) {
                for (Equipamiento e : co.getExtras()) {
                    String nombre = e.getNombre();
                    numEquipamiento.put(nombre, numEquipamiento.getOrDefault(nombre, 0) + 1);
                }
            }
        }

        StringBuilder informe = new StringBuilder();
        informe.append("=== INFORME DEL CONCESIONARIO ===\n");
        informe.append("Número total de coches: ").append(numeroDeCoches).append("\n\n");

        informe.append("--- COCHES POR MARCA ---\n");
        for (Map.Entry<String, List<Coche>> entry : grupoMarca.entrySet()) {
            informe.append(entry.getKey())
                    .append(" (").append(entry.getValue().size()).append(" coches):\n");
            for (Coche coche : entry.getValue()) {
                informe.append("  - Matrícula: ").append(coche.getMatricula())
                        .append(" | Modelo: ").append(coche.getModelo())
                        .append(" | Extras: ").append(coche.getExtras())
                        .append("\n");
            }
        }

        informe.append("\n--- EQUIPAMIENTO MÁS REPETIDO ---\n");
        String equipamientoTop = "Ninguno";
        int maxRepeticiones = 0;

        for (Map.Entry<String, Integer> entry : numEquipamiento.entrySet()) {
            if (entry.getValue() > maxRepeticiones) {
                maxRepeticiones = entry.getValue();
                equipamientoTop = entry.getKey();
            }
        }

        if (maxRepeticiones > 0) {
            informe.append(equipamientoTop)
                    .append(": ")
                    .append(maxRepeticiones)
                    .append(" unidades\n");
        } else {
            informe.append("No hay equipamiento registrado.\n");
        }

        try {
            Files.writeString(rutaInforme, informe.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new CocheException("No se ha podido generar el informe: " + e.getMessage());
        }
    }
}
