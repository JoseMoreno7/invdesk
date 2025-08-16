package model;

public class Proveedor {
    private final int id;
    private final String nombre; // desde persona (razon_social o nombres)

    public Proveedor(int id, String nombre) { this.id = id; this.nombre = nombre; }
    public int getId() { return id; }
    public String getNombre() { return nombre; }
    @Override public String toString() { return nombre; }
}
