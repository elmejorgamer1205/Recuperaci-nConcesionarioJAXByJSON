package model;

import exceptions.CocheException;
import jakarta.xml.bind.annotation.*;

import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class Coche {
    @XmlElement(name = "matricula-coche")
    private String matricula;
    @XmlAttribute
    private int id;
    @XmlTransient
    private static int idTotal = 1;
    private String marca;
    private String modelo;
    @XmlElementWrapper(name = "equipamiento")
    @XmlElement(name = "extra")
    private List<Equipamiento> extras;

    public Coche(String matricula, int id, String marca, String modelo, List<Equipamiento> extras) {
        this.matricula = matricula;
        this.id = id;
        this.marca = marca;
        this.modelo = modelo;
        this.extras = extras;
    }

    public Coche() {
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public static int getIdTotal() {
        return idTotal;
    }

    public static void setIdTotal(int idTotal) {
        Coche.idTotal = idTotal;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public List<Equipamiento> getExtras() {
        return extras;
    }

    public void setExtras(List<Equipamiento> extras) {
        this.extras = extras;
    }

    @Override
    public String toString() {
        return "Coche{" +
                "matricula='" + matricula + '\'' +
                ", id=" + id +
                ", marca='" + marca + '\'' +
                ", modelo='" + modelo + '\'' +
                ", extras=" + extras +
                '}';
    }
}
