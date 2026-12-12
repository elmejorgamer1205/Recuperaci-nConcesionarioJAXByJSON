package main;

import exceptions.CocheException;
import exceptions.MiEntrdadaSalidaException;
import model.Coche;
import model.Equipamiento;
import service.GestorConcesionario;
import utils.MiEntradaSalida;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Desde esta clase inicio el programa y presento el menú del concesionario.
 */
public class Main {

    public static void main(String[] args) {
        // Cargo las rutas configuradas para los ficheros que usa el programa.
        Properties propiedades = new Properties();
        try (InputStream entrada = Main.class.getResourceAsStream("/config.properties")) {
            if (entrada != null) {
                propiedades.load(entrada);
            }
        } catch (IOException e) {
            System.out.println("No se pudo leer la configuración: " + e.getMessage());
            return;
        }

        Path rutaBBDD = Path.of(propiedades.getProperty("bbdd", "src/main/resources/BBDD.xml"));
        Path rutaCSV = Path.of(propiedades.getProperty("csv", "src/main/resources/BBDDejemplo.csv"));
        Path rutaJSONConcesionario = Path.of(propiedades.getProperty("jsonConcesionario", "src/main/resources/concesionario_prueba.json"));
        Path rutaJSONCoche = Path.of(propiedades.getProperty("jsonCoche", "src/main/resources/coche_prueba.json"));
        Path rutaExportacionBBDD = Path.of(propiedades.getProperty("jsonExportacionBBDD", "src/main/resources/concesionario_exportado.json"));
        Path rutaExportacionCoche = Path.of(propiedades.getProperty("jsonExportacionCoche", "src/main/resources/coche_exportado.json"));
        Path rutaInforme = Path.of(propiedades.getProperty("informe", "src/main/resources/informe_concesionario.txt"));

        try {
            // Creo el gestor, que carga y guarda los datos del concesionario en el XML.
            GestorConcesionario gestor = new GestorConcesionario(rutaBBDD);
            int opcion;
            do {
                // Muestro las operaciones disponibles y leo la opción elegida.
                System.out.println("\n=== GESTIÓN DEL CONCESIONARIO ===");
                System.out.println("1. Importar coches desde CSV");
                System.out.println("2. Insertar un coche nuevo");
                System.out.println("3. Ordenar coches por matrícula");
                System.out.println("4. Borrar un coche");
                System.out.println("5. Modificar un coche");
                System.out.println("6. Exportar a JSON");
                System.out.println("7. Importar desde JSON");
                System.out.println("8. Generar informe resumen");
                System.out.println("0. Salir");
                opcion = MiEntradaSalida.leerEnteroRango("Elige una opción: ", 0, 8);

                try {
                    // Llamo al gestor para realizar la operación seleccionada.
                    switch (opcion) {
                    case 1 -> System.out.println("Coches importados: " + gestor.insertarDesdeCSV(rutaCSV));
                    case 2 -> {
                        // Pido los datos del coche y, si los hay, sus extras.
                        String matricula = MiEntradaSalida.leerLinea("Matrícula: ").trim();
                        String marca = MiEntradaSalida.leerLinea("Marca: ").trim();
                        String modelo = MiEntradaSalida.leerLinea("Modelo: ").trim();
                        List<Equipamiento> extras = new ArrayList<>();
                        char agregarExtra;
                        do {
                            if (MiEntradaSalida.leerSN("¿Añadir un extra? (S/N): ") == 'S') {
                                String nombreExtra = MiEntradaSalida.leerLinea("Nombre del extra: ").trim();
                                extras.add(new Equipamiento(nombreExtra));
                                agregarExtra = 'S';
                            } else {
                                agregarExtra = 'N';
                            }
                        } while (agregarExtra == 'S');
                        gestor.insertar(new Coche(matricula, 0, marca, modelo, extras));
                        System.out.println("Coche insertado correctamente.");
                    }
                    case 3 -> {
                        gestor.ordenarPorMatricula();
                        System.out.println("Coches ordenados por matrícula.");
                    }
                    case 4 -> {
                        String matricula = MiEntradaSalida.leerLinea("Matrícula del coche que se borrará: ").trim();
                        gestor.borrar(matricula);
                        System.out.println("Coche borrado correctamente.");
                    }
                    case 5 -> {
                        // Busco el coche por matrícula; solo pido los campos que se pueden modificar.
                        String matricula = MiEntradaSalida.leerLinea("Matrícula del coche que se modificará: ").trim();
                        Coche coche = gestor.buscarMatricula(matricula);
                        if (coche == null) {
                            System.out.println("No se encontró un coche con esa matrícula.");
                            break;
                        }
                        String marca = MiEntradaSalida.leerLinea("Nueva marca: ").trim();
                        String modelo = MiEntradaSalida.leerLinea("Nuevo modelo: ").trim();
                        List<Equipamiento> extras = new ArrayList<>();
                        char agregarExtra;
                        do {
                            if (MiEntradaSalida.leerSN("¿Añadir un extra? (S/N): ") == 'S') {
                                String nombreExtra = MiEntradaSalida.leerLinea("Nombre del extra: ").trim();
                                extras.add(new Equipamiento(nombreExtra));
                                agregarExtra = 'S';
                            } else {
                                agregarExtra = 'N';
                            }
                        } while (agregarExtra == 'S');
                        gestor.modificarCoche(matricula, marca, modelo, extras);
                        System.out.println("Coche modificado correctamente.");
                    }
                    case 6 -> {
                        // Elijo si exporto todo el concesionario o solo un coche.
                        int tipoExportacion = MiEntradaSalida.leerEnteroRango(
                                "1. Exportar concesionario completo\n2. Exportar un coche\nElige una opción: ", 1, 2);
                        if (tipoExportacion == 1) {
                            gestor.exportarBBDDJSON(rutaExportacionBBDD);
                            System.out.println("Concesionario exportado a " + rutaExportacionBBDD);
                        } else {
                            String matricula = MiEntradaSalida.leerLinea("Matrícula del coche: ").trim();
                            gestor.exportarCocheJSON(matricula, rutaExportacionCoche);
                            System.out.println("Coche exportado a " + rutaExportacionCoche);
                        }
                    }
                    case 7 -> {
                        // Elijo si importo un concesionario entero o un único coche.
                        int tipoImportacion = MiEntradaSalida.leerEnteroRango(
                                "1. Importar concesionario completo\n2. Importar un coche\nElige una opción: ", 1, 2);
                        if (tipoImportacion == 1) {
                            gestor.importarDesdeJSON(rutaJSONConcesionario);
                            System.out.println("Concesionario importado desde " + rutaJSONConcesionario);
                        } else {
                            gestor.importarCocheDesdeJSON(rutaJSONCoche);
                            System.out.println("Coche importado desde " + rutaJSONCoche);
                        }
                    }
                    case 8 -> {
                        // Pido al gestor que genere el informe resumen.
                        gestor.crearResumen(rutaInforme);
                        System.out.println("Informe creado en " + rutaInforme);
                    }
                    case 0 -> System.out.println("Programa finalizado.");
                    }
                } catch (CocheException e) {
                    // Muestro el error y dejo que se pueda elegir otra operación.
                    System.out.println("Error: " + e.getMessage());
                }
            } while (opcion != 0);
        } catch (CocheException | MiEntrdadaSalidaException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
