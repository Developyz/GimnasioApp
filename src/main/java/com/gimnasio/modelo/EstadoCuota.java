package com.gimnasio.modelo;

/**
 * Estado de la cuota de un socio, calculado a partir de la fecha de
 * vencimiento de su último pago. Nunca se guarda en la base de datos:
 * se recalcula en el momento para que nunca quede desactualizado.
 *
 * El color de cada estado vive en app.css (una clase "pill-estado-*" por
 * constante), no acá — antes cada uno traía su propio hex como String y
 * CeldaEstado lo aplicaba con setStyle(), duplicando en el .java los
 * mismos colores que ya estaban en la hoja de estilos. Acá solo queda el
 * nombre de la clase CSS que le corresponde a cada uno.
 */
public enum EstadoCuota {

    AL_DIA("Al día", "pill-estado-al-dia"),
    POR_VENCER("Por vencer", "pill-estado-por-vencer"),
    VENCIDO("Vencido", "pill-estado-vencido"),
    SIN_PAGOS("Sin pagos registrados", "pill-estado-sin-pagos");

    private final String etiqueta;
    private final String claseCssPill;

    EstadoCuota(String etiqueta, String claseCssPill) {
        this.etiqueta = etiqueta;
        this.claseCssPill = claseCssPill;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getClaseCssPill() {
        return claseCssPill;
    }
}
