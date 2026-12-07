package arch;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;

public class VentanaBiblioTech extends JFrame {
    private final BaseDatos base;
    private Biblioteca biblioteca;
    private JRadioButton rbLibro, rbRevista;
    private JTextField txtCodMat, txtTituloMat, txtAutorNum, txtIsbnMes, txtEjempAnio;
    private JButton btnAgregarMat;
    private JTextField txtNombreUsr, txtCorreoUsr, txtCodUsr, txtCodPago;
    private JComboBox<String> cbCarrera;
    private JButton btnAgregarUsr, btnPagarMulta;
    private JTextField txtCodAluPrest, txtCodMatPrest;
    private JLabel diasRetraso;
    private Timer consultaRetraso;
    private int revisionRetraso;
    private JButton btnDevolver;
    private JPanel panelResultados;
    private JButton btnVerCatalogo, btnVerAlumnos, btnVerPrestamos;
    private JButton btnGuardarDat, btnExportarTxt;

    public VentanaBiblioTech() {
        this(new BaseDatos());
    }

    VentanaBiblioTech(BaseDatos base) {
        this.base = base;
        JTextField codigo = new JTextField();
        JPasswordField clave = new JPasswordField();
        Object[] campos = {"Código", codigo, "Contraseña", clave};
        BaseDatos.Perfil perfil;
        while (true) {
            if (JOptionPane.showConfirmDialog(null, campos, "Ingresar a BiblioTech",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
                dispose();
                return;
            }
            String password = new String(clave.getPassword());
            clave.setText("");
            try {
                String usuario = codigo.getText().trim();
                if (usuario.isBlank() || password.isEmpty())
                    throw new IllegalArgumentException("Completa el código y la contraseña.");
                perfil = base.entrar(usuario, password);
                if (perfil == BaseDatos.Perfil.BIBLIOTECARIO) biblioteca = base.consultar();
                break;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, "No se pudo ingresar. " + ex.getMessage());
            }
        }
        setTitle("BiblioTech | " + codigo.getText().trim());
        setSize(900, 620);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        if (perfil == BaseDatos.Perfil.ADMIN) crearVistaAdmin();
        else if (perfil != BaseDatos.Perfil.BIBLIOTECARIO)
            crearVistaAlumno(perfil == BaseDatos.Perfil.ALUMNO_PENDIENTE);
        else {
            createContents();
            mostrarCatalogo();
        }
        setVisible(true);
    }

    private boolean cambiarClaveAlumno() {
        JPasswordField actual = new JPasswordField();
        JPasswordField nueva = new JPasswordField();
        JPasswordField repetir = new JPasswordField();
        Object[] campos = {"Contraseña actual o temporal", actual, "Nueva contraseña (8 dígitos)", nueva, "Repite la contraseña", repetir};
        if (JOptionPane.showConfirmDialog(this, campos, "Cambiar contraseña",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return false;
        String anterior = new String(actual.getPassword());
        String clave = new String(nueva.getPassword());
        if (anterior.isEmpty() || !clave.matches("[0-9]{8}") || !clave.equals(new String(repetir.getPassword()))
                || clave.equals(anterior)) {
            JOptionPane.showMessageDialog(this, "Ingresa tu contraseña actual y confirma una nueva de exactamente 8 dígitos.");
            return false;
        }
        try {
            base.cambiarClaveAlumno(anterior, clave);
            JOptionPane.showMessageDialog(this, "Contraseña actualizada.");
            return true;
        } catch (java.sql.SQLException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo cambiar la contraseña. " + ex.getMessage());
            return false;
        }
    }

    private void crearVistaAdmin() {
        setTitle("BiblioTech | Superadministrador");
        JButton reporte = botonAzul("Exportar reporte TXT");
        reporte.addActionListener(e -> exportarReporteAdmin());
        agregarEncabezado("Superadministrador", reporte);
        JTabbedPane secciones = new JTabbedPane();
        secciones.addTab("Bibliotecarios", tablaConsulta(5, new String[]{"Código", "Nombre", "Correo", "Estado"}));
        secciones.addTab("Alumnos", tablaConsulta(6, new String[]{"Código", "Alumno", "Carrera", "Deuda (S/)", "Estado"}));
        secciones.addTab("Materiales", tablaConsulta(7, new String[]{"Código", "Material", "Tipo", "Ejemplares", "Estado"}));
        secciones.addTab("Préstamos", tablaConsulta(8, new String[]{"N.º", "Código alumno", "Alumno", "Código material", "Material",
                "Prestado el", "Vence", "Devuelto el", "Multa (S/)", "Estado"}));
        add(secciones, BorderLayout.CENTER);
    }

    private void exportarReporteAdmin() {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Guardar reporte general");
        selector.setSelectedFile(new java.io.File("reporte_general_bibliotech.txt"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File archivo = selector.getSelectedFile();
        if (!archivo.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".txt"))
            archivo = new java.io.File(archivo.getPath() + ".txt");
        if (archivo.exists() && JOptionPane.showConfirmDialog(this, "¿Reemplazar " + archivo.getName() + "?",
                "Guardar reporte", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            GestorArchivos.exportarReporteAdmin(base.consultar(), archivo);
            JOptionPane.showMessageDialog(this, "Reporte guardado en " + archivo.getAbsolutePath());
        } catch (java.sql.SQLException | IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo exportar el reporte. " + ex.getMessage());
        }
    }

    private void nuevoBibliotecario(JTable tabla, JLabel mensaje) {
        JTextField nombre = new JTextField(23);
        JTextField correo = new JTextField(23);
        try {
            JLabel codigo = new JLabel(base.siguienteCodigoBibliotecario() + " (asignación automática)");
            Object[] campos = {"Siguiente código", codigo, "Nombre", nombre, "Correo", correo};
            if (JOptionPane.showConfirmDialog(this, campos, "Añadir bibliotecario",
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            if (nombre.getText().isBlank() || correo.getText().isBlank())
                throw new IllegalArgumentException("Completa el nombre y el correo.");
            String asignado = base.registrarBibliotecario(nombre.getText().trim(), correo.getText().trim());
            cargarTabla(tabla, mensaje, 5);
            try {
                entregarClave("Bibliotecario", asignado);
            } catch (java.sql.SQLException ex) {
                JOptionPane.showMessageDialog(this, "La ficha " + asignado
                        + " se guardó. Selecciónala y pulsa Generar contraseña.\n" + ex.getMessage());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void claveAlumno() {
        String codigo = JOptionPane.showInputDialog(this, "Código del alumno registrado");
        if (codigo != null && !codigo.isBlank()) {
            try {
                if (confirmarClave(codigo.trim())) entregarClave("Alumno", codigo.trim());
            } catch (java.sql.SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    private void entregarClave(String perfil, String codigo) throws java.sql.SQLException {
        JTextField resultado = new JTextField(base.altaCuenta(perfil, codigo), 30);
        resultado.setEditable(false);
        JTextField campoCodigo = new JTextField(codigo, 16);
        campoCodigo.setEditable(false);
        JButton copiarCodigo = botonAzul("Copiar código");
        copiarCodigo.addActionListener(e -> copiar(codigo));
        JButton copiarClave = botonAzul("Copiar contraseña");
        copiarClave.addActionListener(e -> copiar(resultado.getText()));
        String instruccion = perfil.equals("Alumno") ? "Entrega esta clave temporal al alumno."
                : "Entrega esta contraseña al bibliotecario.";
        JOptionPane.showMessageDialog(this, new Object[]{"Código", campoCodigo, copiarCodigo, instruccion, resultado, copiarClave},
                "Cuenta creada", JOptionPane.INFORMATION_MESSAGE);
    }

    private JButton botonAzul(String texto) {
        JButton boton = new JButton(texto);
        boton.setBackground(new Color(0x1B365D));
        boton.setForeground(Color.WHITE);
        return boton;
    }

    private void copiar(String texto) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new java.awt.datatransfer.StringSelection(texto), null);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, "Intenta copiar de nuevo.");
        }
    }

    private boolean confirmarClave(String codigo) {
        return JOptionPane.showConfirmDialog(this, "¿Generar una contraseña para " + codigo
                + "? Si ya tiene una, dejará de funcionar.", "Generar contraseña",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void actualizarCodigoAlumno() {
        try {
            txtCodUsr.setText(base.siguienteCodigoAlumno());
        } catch (java.sql.SQLException ex) {
            txtCodUsr.setText("Al guardar");
        }
    }

    private void crearVistaAlumno(boolean pendiente) {
        JButton cambiar = botonAzul("Cambiar contraseña");
        agregarEncabezado("Alumno", cambiar);
        cambiar.addActionListener(e -> {
            if (cambiarClaveAlumno() && pendiente) {
                getContentPane().removeAll();
                crearVistaAlumno(false);
                revalidate();
                repaint();
            }
        });
        if (pendiente) {
            JLabel aviso = new JLabel("Elige tu contraseña para activar tu cuenta.", SwingConstants.CENTER);
            add(aviso, BorderLayout.CENTER);
            return;
        }
        JTabbedPane secciones = new JTabbedPane();
        secciones.addTab("Catálogo", tablaConsulta(0, new String[]{"Código", "Material", "Tipo", "Ejemplares", "Estado"}));
        secciones.addTab("Mis préstamos", tablaConsulta(1, new String[]{"Código material", "Material", "Vence", "Devolución", "Multa (S/)", "Estado"}));
        secciones.addTab("Mi deuda", tablaConsulta(2, new String[]{"Código material", "Material", "Fecha de devolución", "Multa original (S/)", "Estado"}));
        secciones.addTab("Mis solicitudes", tablaConsulta(3, new String[]{"Código material", "Material", "Fecha", "Estado"}));
        add(secciones, BorderLayout.CENTER);
    }

    private JPanel tablaConsulta(int vista, String[] columnas) {
        JTable tabla = crearTabla(columnas);
        JLabel mensaje = new JLabel(" ");
        JButton actualizar = botonAzul("Actualizar");
        actualizar.addActionListener(e -> cargarTabla(tabla, mensaje, vista));
        JPanel acciones = new JPanel();
        acciones.add(actualizar);
        if (vista == 0) {
            JButton solicitar = botonAzul("Solicitar préstamo");
            acciones.add(solicitar);
            solicitar.setEnabled(false);
            tabla.getSelectionModel().addListSelectionListener(e -> {
                int fila = tabla.getSelectedRow();
                solicitar.setEnabled(fila >= 0 && "Disponible".equals(tabla.getValueAt(fila, 4)));
            });
            solicitar.addActionListener(e -> {
                int fila = tabla.getSelectedRow();
                if (fila < 0) return;
                try {
                    base.solicitar(tabla.getValueAt(fila, 0).toString());
                    mensaje.setText("Solicitud enviada al bibliotecario. Consulta el estado en Mis solicitudes.");
                } catch (java.sql.SQLException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });
        }
        if (vista == 4) {
            JButton aprobar = new JButton("Aprobar");
            JButton rechazar = new JButton("Rechazar");
            acciones.add(aprobar);
            acciones.add(rechazar);
            aprobar.setEnabled(false);
            rechazar.setEnabled(false);
            tabla.getSelectionModel().addListSelectionListener(e -> {
                boolean seleccion = tabla.getSelectedRow() >= 0;
                aprobar.setEnabled(seleccion);
                rechazar.setEnabled(seleccion);
            });
            aprobar.addActionListener(e -> resolverSolicitud(tabla, mensaje, true));
            rechazar.addActionListener(e -> resolverSolicitud(tabla, mensaje, false));
        }
        if (vista == 5) {
            JButton nuevo = new JButton("Añadir bibliotecario");
            JButton clave = new JButton("Generar contraseña");
            clave.setEnabled(false);
            tabla.getSelectionModel().addListSelectionListener(e -> clave.setEnabled(tabla.getSelectedRow() >= 0));
            nuevo.addActionListener(e -> nuevoBibliotecario(tabla, mensaje));
            clave.addActionListener(e -> {
                int fila = tabla.getSelectedRow();
                if (fila < 0) return;
                try {
                    String codigo = tabla.getValueAt(fila, 0).toString();
                    if (confirmarClave(codigo)) entregarClave("Bibliotecario", codigo);
                } catch (java.sql.SQLException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage());
                }
            });
            acciones.add(nuevo);
            acciones.add(clave);
        }
        if (vista == 5 || vista == 6) {
            acciones.add(botonEliminarPersona(tabla, vista == 5 ? "Bibliotecario" : "Alumno",
                    () -> cargarTabla(tabla, mensaje, vista)));
        }
        JPanel pie = new JPanel(new BorderLayout());
        pie.add(acciones, BorderLayout.NORTH);
        pie.add(mensaje, BorderLayout.SOUTH);
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        if (vista == 2) {
            JLabel ayuda = new JLabel("El saldo es el total por pagar. Las multas de la tabla quedan en el historial después del pago.");
            pie.add(ayuda, BorderLayout.CENTER);
        }
        panel.add(pie, BorderLayout.SOUTH);
        cargarTabla(tabla, mensaje, vista);
        return panel;
    }

    private void cargarTabla(JTable tabla, JLabel mensaje, int vista) {
        try {
            Object[][] filas = vista >= 5 ? base.consultaAdmin(vista - 5)
                    : (vista == 4 ? base.solicitudesPendientes() : base.consultaAlumno(vista));
            javax.swing.table.DefaultTableModel modelo = (javax.swing.table.DefaultTableModel) tabla.getModel();
            modelo.setRowCount(0);
            for (Object[] fila : filas) modelo.addRow(fila);
            if (vista == 2) {
                double saldo = base.saldoAlumno();
                mensaje.setText(String.format("Saldo por pagar: S/ %.2f", saldo)
                        + (saldo == 0 ? " | Sin deuda" : " | Pendiente"));
                mensaje.setForeground(new Color(saldo == 0 ? 0x185C39 : 0x9C2828));
                mensaje.setFont(mensaje.getFont().deriveFont(Font.BOLD, 15f));
            } else {
                mensaje.setText(filas.length == 0 ? "Sin registros." : filas.length + " registro(s)");
            }
        } catch (java.sql.SQLException ex) {
            mensaje.setText("No se pudo cargar la lista.");
        }
    }

    private void resolverSolicitud(JTable tabla, JLabel mensaje, boolean aprobar) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        try {
            base.resolverSolicitud(((Number) tabla.getValueAt(fila, 0)).intValue(), aprobar);
            cargarTabla(tabla, mensaje, 4);
            if (aprobar && respaldarCambio()) mostrarPrestamos();
        } catch (java.sql.SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private JTable crearTabla(String[] columnas) {
        JTable tabla = new JTable(new javax.swing.table.DefaultTableModel(columnas, 0) {
            public boolean isCellEditable(int fila, int columna) { return false; }
        });
        tabla.setRowHeight(34);
        tabla.setIntercellSpacing(new Dimension(6, 3));
        tabla.setFont(tabla.getFont().deriveFont(14f));
        tabla.getTableHeader().setFont(tabla.getTableHeader().getFont().deriveFont(Font.BOLD, 14f));
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getColumnModel().getColumn(columnas.length - 1)
                .setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccionado,
                    boolean foco, int fila, int columna) {
                JLabel etiqueta = (JLabel) super.getTableCellRendererComponent(t, valor, false, foco, fila, columna);
                String estado = String.valueOf(valor);
                if (estado.equals("Disponible") || estado.equals("Sin deuda") || estado.equals("Devuelto") || estado.equals("Aprobada") || estado.equals("Habilitada")) {
                    etiqueta.setBackground(new Color(0xE4F3EA));
                    etiqueta.setForeground(new Color(0x185C39));
                } else if (estado.equals("No disponible") || estado.equals("Vencido") || estado.equals("Rechazada") || estado.equals("Por pagar") || estado.equals("Deshabilitada")
                        || (t.getColumnCount() == 5 && t.getColumnName(3).equals("Deuda (S/)") && estado.equals("Pendiente"))) {
                    etiqueta.setBackground(new Color(0xFBE7E7));
                    etiqueta.setForeground(new Color(0x9C2828));
                } else {
                    etiqueta.setBackground(new Color(0xFFF2D0));
                    etiqueta.setForeground(new Color(0x6B490A));
                }
                etiqueta.setHorizontalAlignment(SwingConstants.CENTER);
                return etiqueta;
            }
        });
        return tabla;
    }

    private void agregarEncabezado(String perfil, JButton... botones) {
        JPanel panelNorte = new JPanel(new BorderLayout(12, 8));
        panelNorte.setBackground(new Color(0x1B365D));
        panelNorte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, new Color(0xC59B27)),
                BorderFactory.createEmptyBorder(12, 16, 10, 16)));
        JPanel encabezado = new JPanel(new GridLayout(2, 1));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("BiblioTech");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 27f));
        titulo.setForeground(Color.WHITE);
        JLabel subtitulo = new JLabel("Sistema de gestión bibliotecaria · " + perfil);
        subtitulo.setForeground(new Color(0xE4ECF6));
        encabezado.add(titulo);
        encabezado.add(subtitulo);
        panelNorte.add(encabezado, BorderLayout.WEST);
        JPanel herramientas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        herramientas.setOpaque(false);
        for (JButton boton : botones) {
            boton.setBackground(new Color(0x2D4D76));
            boton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0x7892B3)),
                    BorderFactory.createEmptyBorder(7, 12, 7, 12)));
            herramientas.add(boton);
        }
        panelNorte.add(herramientas, BorderLayout.CENTER);
        add(panelNorte, BorderLayout.NORTH);
    }

    private void createContents() {
        Color fondo = new Color(0xF8F9FA);
        Color azul = new Color(0x1B365D);
        Color dorado = new Color(0xC59B27);
        getContentPane().setBackground(fondo);
        UIManager.put("Panel.background", fondo);
        UIManager.put("RadioButton.background", fondo);
        UIManager.put("CheckBox.background", fondo);
        UIManager.put("Label.foreground", azul);
        Listener listener = new Listener();
        btnGuardarDat = botonAzul("Respaldar DAT");
        btnExportarTxt = botonAzul("Exportar TXT");
        JButton claveAlumno = botonAzul("Crear clave de alumno");
        btnGuardarDat.addActionListener(listener);
        btnExportarTxt.addActionListener(listener);
        claveAlumno.addActionListener(e -> claveAlumno());
        agregarEncabezado("Bibliotecario", btnGuardarDat, btnExportarTxt, claveAlumno);
        JPanel panelOeste = new JPanel();
        panelOeste.setLayout(new BoxLayout(panelOeste, BoxLayout.Y_AXIS));
        panelOeste.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 4));
        JPanel panelMat = new JPanel(new GridLayout(0, 2, 8, 6));
        rbLibro = new JRadioButton("Libro", true);
        rbRevista = new JRadioButton("Revista");
        ButtonGroup grupoMat = new ButtonGroup();
        grupoMat.add(rbLibro);
        grupoMat.add(rbRevista);
        JPanel pRadioMat = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pRadioMat.add(rbLibro);
        pRadioMat.add(rbRevista);
        txtCodMat = new JTextField(10);
        txtCodMat.setEditable(false);
        actualizarCodigoMaterial();
        txtTituloMat = new JTextField(10);
        txtAutorNum = new JTextField(10);
        txtIsbnMes = new JTextField(10);
        txtEjempAnio = new JTextField(10);
        btnAgregarMat = new JButton("Registrar Material");
        btnAgregarMat.addActionListener(listener);
        panelMat.add(new JLabel("Tipo:"));
        panelMat.add(pRadioMat);
        panelMat.add(new JLabel("Código:"));
        panelMat.add(txtCodMat);
        panelMat.add(new JLabel("Título:"));
        panelMat.add(txtTituloMat);
        JLabel etiquetaAutor = new JLabel("Autor:");
        JLabel etiquetaIsbn = new JLabel("ISBN:");
        etiquetaIsbn.setToolTipText("Número internacional que identifica la edición del libro.");
        txtIsbnMes.setToolTipText(etiquetaIsbn.getToolTipText());
        JLabel etiquetaEjemplares = new JLabel("Ejemplares:");
        ActionListener cambiarTipo = e -> {
            boolean libro = rbLibro.isSelected();
            etiquetaAutor.setText(libro ? "Autor:" : "Número:");
            etiquetaIsbn.setText(libro ? "ISBN:" : "Mes:");
            etiquetaIsbn.setToolTipText(libro ? "Número internacional que identifica la edición del libro." : null);
            txtIsbnMes.setToolTipText(etiquetaIsbn.getToolTipText());
            etiquetaEjemplares.setText(libro ? "Ejemplares:" : "Año:");
            txtAutorNum.setText("");
            txtIsbnMes.setText("");
            txtEjempAnio.setText("");
            actualizarCodigoMaterial();
        };
        rbLibro.addActionListener(cambiarTipo);
        rbRevista.addActionListener(cambiarTipo);
        panelMat.add(etiquetaAutor);
        panelMat.add(txtAutorNum);
        panelMat.add(etiquetaIsbn);
        panelMat.add(txtIsbnMes);
        panelMat.add(etiquetaEjemplares);
        panelMat.add(txtEjempAnio);
        panelMat.add(new JLabel(""));
        panelMat.add(btnAgregarMat);
        JPanel panelUsr = new JPanel(new GridLayout(0, 2, 8, 6));
        txtNombreUsr = new JTextField(10);
        txtCorreoUsr = new JTextField(10);
        txtCodUsr = new JTextField(10);
        txtCodUsr.setEditable(false);
        actualizarCodigoAlumno();
        String[] carreras = {
            "Agronomía",
            "Biología",
            "Ciencias de la Nutrición",
            "Enfermería",
            "Ingeniería Pesquera",
            "Medicina",
            "Arquitectura",
            "Ciencias de la Computación",
            "Física",
            "Ingeniería Ambiental",
            "Ingeniería Civil",
            "Ingeniería de Industrias Alimentarias",
            "Ingeniería de Materiales",
            "Ingeniería de Minas",
            "Ingeniería de Sistemas",
            "Ingeniería de Telecomunicaciones",
            "Ingeniería Eléctrica",
            "Ingeniería Electrónica",
            "Ingeniería Geofísica",
            "Ingeniería Geológica",
            "Ingeniería Industrial",
            "Ingeniería Mecánica",
            "Ingeniería Metalúrgica",
            "Ingeniería Química",
            "Ingeniería Sanitaria",
            "Matemáticas",
            "Química",
            "Administración",
            "Antropología",
            "Artes – Artes Plásticas",
            "Artes – Música",
            "Banca y Seguros",
            "Ciencias de la Comunicación – Periodismo",
            "Ciencias de la Comunicación – Relaciones Públicas",
            "Contabilidad",
            "Derecho",
            "Economía",
            "Educación Inicial",
            "Educación Primaria",
            "Educación Secundaria – Ciencias Naturales",
            "Educación Secundaria – Ciencias Sociales",
            "Educación Secundaria – Educación Física",
            "Educación Secundaria – Filosofía y Psicología",
            "Educación Secundaria – Físico Matemática",
            "Educación Secundaria – Idiomas (Inglés)",
            "Educación Secundaria – Lengua, Literatura, Filosofía y Psicología",
            "Educación Secundaria – Matemática, Computación e Informática",
            "Filosofía",
            "Finanzas",
            "Gestión Pública",
            "Gestión – Gestión de Empresas",
            "Gestión – Gestión de Proyectos",
            "Historia",
            "Literatura y Lingüística",
            "Marketing",
            "Psicología",
            "Relaciones Industriales",
            "Sociología",
            "Trabajo Social",
            "Turismo y Hotelería"
        };
        cbCarrera = new JComboBox<>(carreras);
        cbCarrera.setPrototypeDisplayValue("Ingeniería de Telecomunicaciones");
        cbCarrera.setSelectedItem("Ingeniería de Sistemas");
        btnAgregarUsr = new JButton("Registrar");
        btnPagarMulta = new JButton("Pagar Multa");
        btnAgregarUsr.addActionListener(listener);
        btnPagarMulta.addActionListener(listener);
        panelUsr.add(new JLabel("Nombre:"));
        panelUsr.add(txtNombreUsr);
        panelUsr.add(new JLabel("Correo:"));
        panelUsr.add(txtCorreoUsr);
        panelUsr.add(new JLabel("Código:"));
        panelUsr.add(txtCodUsr);
        panelUsr.add(new JLabel("Carrera:"));
        panelUsr.add(cbCarrera);
        panelUsr.add(new JLabel());
        panelUsr.add(btnAgregarUsr);
        JPanel panelPago = new JPanel(new GridLayout(0, 2, 8, 6));
        txtCodPago = new JTextField(10);
        panelPago.add(new JLabel("Código del alumno:"));
        panelPago.add(txtCodPago);
        panelPago.add(new JLabel());
        panelPago.add(btnPagarMulta);
        separarFormulario(panelPago, "Pago de multas");
        JPanel panelPrest = new JPanel(new GridLayout(0, 2, 8, 6));
        txtCodAluPrest = new JTextField(10);
        txtCodMatPrest = new JTextField(10);
        diasRetraso = new JLabel(" ");
        btnDevolver = new JButton("Registrar devolución");
        btnDevolver.addActionListener(listener);
        prepararConsultaRetraso();
        panelPrest.add(new JLabel("Código Alumno:"));
        panelPrest.add(txtCodAluPrest);
        panelPrest.add(new JLabel("Código Material:"));
        panelPrest.add(txtCodMatPrest);
        panelPrest.add(new JLabel("Días de retraso:"));
        panelPrest.add(diasRetraso);
        panelPrest.add(new JLabel());
        panelPrest.add(btnDevolver);
        separarFormulario(panelMat, "Registro de materiales");
        separarFormulario(panelUsr, "Registro de alumnos");
        separarFormulario(panelPrest, "Devoluciones");
        btnPagarMulta.setToolTipText("Escribe el código del alumno. El pago cancela todo su saldo.");
        panelOeste.add(panelMat);
        panelOeste.add(Box.createVerticalStrut(10));
        panelOeste.add(panelUsr);
        panelOeste.add(Box.createVerticalStrut(10));
        panelOeste.add(panelPago);
        panelOeste.add(Box.createVerticalStrut(10));
        panelOeste.add(panelPrest);
        JPanel columna = new JPanel(new BorderLayout());
        columna.add(panelOeste, BorderLayout.NORTH);
        addWindowStateListener(new WindowStateListener() {
            public void windowStateChanged(WindowEvent e) {
                int margen = (e.getNewState() & MAXIMIZED_VERT) != 0 ? 36 : 0;
                columna.setBorder(BorderFactory.createEmptyBorder(margen, 0, 0, 0));
                columna.revalidate();
            }
        });
        JScrollPane scrollFormularios = new JScrollPane(columna);
        scrollFormularios.setBorder(null);
        scrollFormularios.getVerticalScrollBar().setUnitIncrement(18);
        int ancho = panelOeste.getPreferredSize().width
                + scrollFormularios.getVerticalScrollBar().getPreferredSize().width;
        scrollFormularios.setPreferredSize(new Dimension(ancho, panelOeste.getPreferredSize().height));
        add(scrollFormularios, BorderLayout.WEST);
        JPanel panelCentro = new JPanel(new BorderLayout(5, 5));
        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnVerCatalogo = botonAzul("Catálogo");
        btnVerAlumnos = botonAzul("Alumnos");
        btnVerPrestamos = botonAzul("Préstamos");
        btnVerCatalogo.addActionListener(listener);
        btnVerAlumnos.addActionListener(listener);
        btnVerPrestamos.addActionListener(listener);
        panelBotones.add(btnVerCatalogo);
        panelBotones.add(btnVerAlumnos);
        panelBotones.add(btnVerPrestamos);
        JButton btnSolicitudes = botonAzul("Solicitudes");
        panelBotones.add(btnSolicitudes);
        btnSolicitudes.addActionListener(e -> {
            JPanel panel = tablaConsulta(4, new String[]{"N.º", "Alumno", "Material", "Fecha", "Estado"});
            panel.setPreferredSize(new Dimension(720, 340));
            JOptionPane.showMessageDialog(this, panel, "Solicitudes pendientes", JOptionPane.PLAIN_MESSAGE);
        });

        panelResultados = new JPanel(new BorderLayout());
        JButton[] acciones = {btnAgregarMat, btnAgregarUsr, btnPagarMulta, btnDevolver};
        for (JButton boton : acciones) {
            boton.setBackground(azul);
            boton.setForeground(Color.WHITE);
        }
        panelCentro.add(panelBotones, BorderLayout.NORTH);
        panelCentro.add(panelResultados, BorderLayout.CENTER);
        add(panelCentro, BorderLayout.CENTER);
    }

    private void separarFormulario(JPanel panel, String titulo) {
        javax.swing.border.TitledBorder borde = BorderFactory.createTitledBorder(titulo);
        borde.setTitleFont(panel.getFont().deriveFont(Font.BOLD, 15f));
        borde.setTitleColor(new Color(0x1B365D));
        panel.setBorder(BorderFactory.createCompoundBorder(borde,
                BorderFactory.createEmptyBorder(5, 7, 7, 7)));
    }

    private void mostrarTabla(String[] columnas, java.util.ArrayList<Object[]> filas) {
        JTable tabla = crearTabla(columnas);
        javax.swing.table.DefaultTableModel modelo = (javax.swing.table.DefaultTableModel) tabla.getModel();
        for (Object[] fila : filas) modelo.addRow(fila);
        panelResultados.removeAll();
        panelResultados.add(new JScrollPane(tabla), BorderLayout.CENTER);
        if ("Ejemplares".equals(columnas[3])) {
            JButton eliminar = botonAzul("Eliminar material");
            JButton actualizar = botonAzul("Actualizar ejemplares");
            actualizar.setToolTipText("Para revistas, registra cada ejemplar como una unidad con su propio código.");
            eliminar.setEnabled(false);
            actualizar.setEnabled(false);
            tabla.getSelectionModel().addListSelectionListener(e -> {
                int fila = tabla.getSelectedRow();
                eliminar.setEnabled(fila >= 0);
                actualizar.setEnabled(fila >= 0 && "Libro".equals(tabla.getValueAt(fila, 2)));
            });
            actualizar.addActionListener(e -> ajustarEjemplares(tabla));
            eliminar.addActionListener(e -> eliminarMaterial(tabla));
            JPanel acciones = new JPanel();
            acciones.add(actualizar);
            acciones.add(eliminar);
            panelResultados.add(acciones, BorderLayout.SOUTH);
        } else if ("Deuda (S/)".equals(columnas[3])) {
            JPanel acciones = new JPanel();
            acciones.add(botonEliminarPersona(tabla, "Alumno", () -> {
                actualizarCodigoAlumno();
                if (respaldarCambio()) mostrarAlumnos();
            }));
            panelResultados.add(acciones, BorderLayout.SOUTH);
        }
        panelResultados.revalidate();
        panelResultados.repaint();
    }

    private void prepararConsultaRetraso() {
        btnDevolver.setEnabled(false);
        consultaRetraso = new Timer(350, e -> mostrarDiasRetraso());
        consultaRetraso.setRepeats(false);
        javax.swing.event.DocumentListener cambios = new javax.swing.event.DocumentListener() {
            private void actualizar() {
                revisionRetraso++;
                diasRetraso.setText(" ");
                diasRetraso.setToolTipText(null);
                btnDevolver.setEnabled(false);
                consultaRetraso.restart();
            }

            public void insertUpdate(javax.swing.event.DocumentEvent e) { actualizar(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { actualizar(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { actualizar(); }
        };
        txtCodAluPrest.getDocument().addDocumentListener(cambios);
        txtCodMatPrest.getDocument().addDocumentListener(cambios);
    }

    private void mostrarDiasRetraso() {
        String alumno = txtCodAluPrest.getText().trim();
        String material = txtCodMatPrest.getText().trim();
        if (alumno.isEmpty() || material.isEmpty()) return;
        int revision = revisionRetraso;
        new SwingWorker<Long, Void>() {
            protected Long doInBackground() throws java.sql.SQLException {
                return base.diasRetraso(alumno, material);
            }

            protected void done() {
                if (revision != revisionRetraso) return;
                try {
                    Long dias = get();
                    diasRetraso.setText(dias == null ? "—" : dias.toString());
                    diasRetraso.setToolTipText(dias == null ? "No hay un préstamo activo con esos códigos." : null);
                    btnDevolver.setEnabled(dias != null);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException ex) {
                    diasRetraso.setText("—");
                    diasRetraso.setToolTipText("No se pudo consultar el préstamo.");
                }
            }
        }.execute();
    }

    private void actualizarCodigoMaterial() {
        try {
            txtCodMat.setText(base.siguienteCodigoMaterial(rbLibro.isSelected()));
        } catch (java.sql.SQLException ex) {
            txtCodMat.setText("Al guardar");
        }
    }

    private void ajustarEjemplares(JTable tabla) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        JComboBox<String> operacion = new JComboBox<>(new String[]{"Añadir", "Retirar"});
        JSpinner cantidad = new JSpinner(new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1));
        Object[] campos = {tabla.getValueAt(fila, 1), "Disponibles: " + tabla.getValueAt(fila, 3),
                "Operación", operacion, "Cantidad", cantidad};
        if (JOptionPane.showConfirmDialog(this, campos, "Actualizar ejemplares",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            cantidad.commitEdit();
            int unidades = (Integer) cantidad.getValue();
            base.ajustarEjemplares(tabla.getValueAt(fila, 0).toString(),
                    operacion.getSelectedIndex() == 0 ? unidades : -unidades);
            if (respaldarCambio()) mostrarCatalogo();
        } catch (java.sql.SQLException | java.text.ParseException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private JButton botonEliminarPersona(JTable tabla, String perfil, Runnable actualizar) {
        String titulo = "Eliminar " + perfil.toLowerCase(java.util.Locale.ROOT);
        JButton boton = botonAzul(titulo);
        boton.setEnabled(false);
        tabla.getSelectionModel().addListSelectionListener(e -> boton.setEnabled(tabla.getSelectedRow() >= 0));
        boton.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) return;
            String codigo = tabla.getValueAt(fila, 0).toString();
            String nombre = tabla.getValueAt(fila, 1).toString();
            if (JOptionPane.showConfirmDialog(this, "¿Eliminar la ficha y la cuenta de " + nombre + " (" + codigo + ")?",
                    titulo, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
            try {
                base.eliminarPersona(perfil, codigo);
                actualizar.run();
            } catch (java.sql.SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });
        return boton;
    }

    private void eliminarMaterial(JTable tabla) {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || JOptionPane.showConfirmDialog(this, "¿Eliminar " + tabla.getValueAt(fila, 1) + "?",
                "Eliminar material", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            base.eliminarMaterial(tabla.getValueAt(fila, 0).toString());
            actualizarCodigoMaterial();
            if (respaldarCambio()) mostrarCatalogo();
        } catch (java.sql.SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void mostrarCatalogo() {
        java.util.ArrayList<Object[]> filas = new java.util.ArrayList<>();
        for (Material m : biblioteca.getMateriales()) {
            int ejemplares = m instanceof Libro ? ((Libro) m).getEjemplares() : (m.esDisponible() ? 1 : 0);
            filas.add(new Object[]{m.getCodigo(), m.getTitulo(), m instanceof Libro ? "Libro" : "Revista",
                    ejemplares, m.esDisponible() ? "Disponible" : "No disponible"});
        }
        mostrarTabla(new String[]{"Código", "Material", "Tipo", "Ejemplares", "Estado"}, filas);
    }

    private void mostrarAlumnos() {
        java.util.ArrayList<Object[]> filas = new java.util.ArrayList<>();
        for (Alumno a : biblioteca.getAlumnos()) {
            filas.add(new Object[]{a.getCodigo(), a.getNombre(), a.getCarrera(), String.format("%.2f", a.getMultas()),
                    a.getMultas() > 0 ? "Pendiente" : "Sin deuda"});
        }
        mostrarTabla(new String[]{"Código", "Alumno", "Carrera", "Deuda (S/)", "Estado"}, filas);
    }

    private void mostrarPrestamos() {
        java.util.ArrayList<Object[]> filas = new java.util.ArrayList<>();
        for (Prestamo p : biblioteca.getPrestamos()) {
            String estado = p.getFechaDevolucion() != null ? "Devuelto"
                    : (p.getFechaLimite().isBefore(java.time.LocalDate.now()) ? "Vencido" : "Activo");
            filas.add(new Object[]{p.getAlumno().getCodigo(), p.getMaterial().getCodigo(), p.getMaterial().getTitulo(), p.getFechaLimite(),
                    p.getFechaDevolucion(), String.format("%.2f", p.getMulta()), estado});
        }
        mostrarTabla(new String[]{"Alumno", "Código material", "Material", "Vence", "Devolución", "Multa (S/)", "Estado"}, filas);
    }

    private boolean respaldarCambio() {
        try {
            biblioteca = base.consultar();
            GestorArchivos.guardarBinario(biblioteca);
            return true;
        } catch (java.sql.SQLException | IOException ex) {
            JOptionPane.showMessageDialog(this, "El cambio ya se guardó en MySQL. "
                    + "Reintenta el respaldo con Respaldar DAT.\n" + ex.getMessage());
            return false;
        }
    }

    private class Listener implements ActionListener {

        public void actionPerformed(ActionEvent e) {
            try {
                ejecutarAccion(e);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(null, "Revisa los campos numéricos.");
            } catch (IOException | java.sql.SQLException ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage());
            }
        }

        private void ejecutarAccion(ActionEvent e) throws IOException, java.sql.SQLException {
            if (e.getSource() == btnGuardarDat) {
                GestorArchivos.guardarBinario(base.consultar());
                JOptionPane.showMessageDialog(null, "Datos guardados en bibliotech.dat.");
            } else if (e.getSource() == btnExportarTxt) {
                GestorArchivos.exportarTexto(base.consultar());
                JOptionPane.showMessageDialog(null, "Reporte generado en reporte_bibliotech.txt.");
            } else if (e.getSource() == btnAgregarMat) {
                String codigo = base.registrarMaterial(rbLibro.isSelected(), txtTituloMat.getText().trim(),
                        txtAutorNum.getText().trim(), txtIsbnMes.getText().trim(),
                        Integer.parseInt(txtEjempAnio.getText().trim()));
                actualizarCodigoMaterial();
                txtTituloMat.setText("");
                txtAutorNum.setText("");
                txtIsbnMes.setText("");
                txtEjempAnio.setText("");
                if (!respaldarCambio()) return;
                mostrarCatalogo();
                JOptionPane.showMessageDialog(VentanaBiblioTech.this, "Material registrado con el código " + codigo + ".");
            } else if (e.getSource() == btnAgregarUsr) {
                String nom = txtNombreUsr.getText().trim();
                String cor = txtCorreoUsr.getText().trim();
                if (nom.isEmpty() || cor.isEmpty()) {
                    JOptionPane.showMessageDialog(null, "Completa nombre y correo.");
                    return;
                }
                String cod = base.registrarAlumno(nom, cor, (String) cbCarrera.getSelectedItem());
                actualizarCodigoAlumno();
                txtNombreUsr.setText("");
                txtCorreoUsr.setText("");
                if (!respaldarCambio()) return;
                mostrarAlumnos();
                JOptionPane.showMessageDialog(null, "Alumno registrado con el código " + cod + ".");
            } else if (e.getSource() == btnPagarMulta) {
                base.pagar(txtCodPago.getText());
                if (!respaldarCambio()) return;
                mostrarAlumnos();
                JOptionPane.showMessageDialog(null, "Multas pagadas.");
            } else if (e.getSource() == btnDevolver) {
                double multa = base.devolver(txtCodAluPrest.getText(), txtCodMatPrest.getText(), 0);
                txtCodAluPrest.setText("");
                txtCodMatPrest.setText("");
                if (!respaldarCambio()) return;
                mostrarPrestamos();
                JOptionPane.showMessageDialog(null, String.format("Devuelto. Multa: S/ %.2f", multa));
            } else if (e.getSource() == btnVerCatalogo) {
                biblioteca = base.consultar();
                mostrarCatalogo();
            } else if (e.getSource() == btnVerAlumnos) {
                biblioteca = base.consultar();
                mostrarAlumnos();
            } else if (e.getSource() == btnVerPrestamos) {
                biblioteca = base.consultar();
                mostrarPrestamos();
            }
        }
    }

    public static void main(String[] args) {
        new VentanaBiblioTech();
    }
}
