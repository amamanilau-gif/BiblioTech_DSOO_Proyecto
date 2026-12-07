package arch;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;

public class VentanaBiblioTech extends JFrame {
    private static final Color AZUL_ACCESO = new Color(0x142D45);
    private static final Color VERDE_LOGO = new Color(0x75D7B5);
    private static final Color FONDO = new Color(0xF5F8FB);
    private static final Color BORDE = new Color(0xD7E2EB);
    private static final Color SELECCION = new Color(0xDDF5EB);
    private static final Color TEXTO_SECUNDARIO = new Color(0x466077);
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
        JTextField codigo = new JTextField(18);
        BaseDatos.Perfil perfil = solicitarAcceso(codigo);
        if (perfil == null) {
            dispose();
            return;
        }
        setTitle("BiblioTech | " + codigo.getText().trim());
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1080, pantalla.width), Math.min(720, pantalla.height));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(FONDO);
        if (perfil == BaseDatos.Perfil.ADMIN) crearVistaAdmin();
        else if (perfil != BaseDatos.Perfil.BIBLIOTECARIO)
            crearVistaAlumno(perfil == BaseDatos.Perfil.ALUMNO_PENDIENTE);
        else {
            createContents();
            mostrarCatalogo();
        }
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private BaseDatos.Perfil solicitarAcceso(JTextField codigo) {
        JDialog acceso = new JDialog(this, "BiblioTech | Inicio de sesión", true);
        acceso.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPasswordField clave = new JPasswordField(18);
        JButton ingresar = botonAzul("Ingresar");
        ingresar.setFont(ingresar.getFont().deriveFont(Font.BOLD, 16f));
        ingresar.setPreferredSize(new Dimension(300, 46));

        JPanel contenido = new JPanel(new GridLayout(1, 2));
        contenido.add(panelMarcaAcceso());
        contenido.add(panelFormularioAcceso(codigo, clave, ingresar));
        contenido.setPreferredSize(new Dimension(820, 460));
        acceso.setContentPane(contenido);
        acceso.getRootPane().setDefaultButton(ingresar);
        acceso.getRootPane().registerKeyboardAction(e -> acceso.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        BaseDatos.Perfil[] resultado = new BaseDatos.Perfil[1];
        ingresar.addActionListener(e -> {
            String usuario = codigo.getText().trim();
            String password = new String(clave.getPassword());
            if (usuario.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(acceso, "Completa el código y la contraseña.");
                (usuario.isEmpty() ? codigo : clave).requestFocusInWindow();
                return;
            }
            clave.setText("");
            try {
                BaseDatos.Perfil perfil = base.entrar(usuario, password);
                if (perfil == BaseDatos.Perfil.BIBLIOTECARIO) biblioteca = base.consultar();
                resultado[0] = perfil;
                acceso.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(acceso, "No se pudo ingresar. " + ex.getMessage(),
                        "Inicio de sesión", JOptionPane.ERROR_MESSAGE);
                clave.requestFocusInWindow();
            }
        });
        acceso.pack();
        acceso.setMinimumSize(acceso.getSize());
        acceso.setLocationRelativeTo(null);
        acceso.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                codigo.requestFocusInWindow();
            }
        });
        acceso.setVisible(true);
        return resultado[0];
    }

    private static JPanel panelMarcaAcceso() {
        JPanel marca = new JPanel(new GridBagLayout());
        marca.setBackground(AZUL_ACCESO);
        JPanel identidad = new JPanel();
        identidad.setOpaque(false);
        identidad.setLayout(new BoxLayout(identidad, BoxLayout.Y_AXIS));

        JComponent logo = crearLogo(88);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel titulo = tituloMarca(48f);
        titulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitulo = new JLabel("Sistema de gestión bibliotecaria");
        subtitulo.setFont(subtitulo.getFont().deriveFont(Font.PLAIN, 16f));
        subtitulo.setForeground(new Color(0xD6E1EC));
        subtitulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        identidad.add(logo);
        identidad.add(Box.createVerticalStrut(20));
        identidad.add(titulo);
        identidad.add(Box.createVerticalStrut(6));
        identidad.add(subtitulo);
        marca.add(identidad);
        return marca;
    }

    private static JComponent crearLogo(int lado) {
        JComponent logo = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.translate((getWidth() - lado) / 2.0, (getHeight() - lado) / 2.0);
                dibujo.scale(lado / 88.0, lado / 88.0);
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(VERDE_LOGO);
                dibujo.fillRoundRect(0, 0, 88, 88, 26, 26);
                dibujo.setColor(AZUL_ACCESO);
                dibujo.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                java.awt.geom.Path2D libro = new java.awt.geom.Path2D.Double();
                libro.moveTo(44, 34);
                libro.quadTo(33, 25, 20, 30);
                libro.lineTo(20, 59);
                libro.quadTo(33, 54, 44, 63);
                libro.quadTo(55, 54, 68, 59);
                libro.lineTo(68, 30);
                libro.quadTo(55, 25, 44, 34);
                libro.closePath();
                dibujo.draw(libro);
                dibujo.drawLine(44, 34, 44, 63);
                dibujo.drawLine(27, 40, 35, 41);
                dibujo.drawLine(27, 47, 35, 48);
                dibujo.drawLine(53, 41, 61, 40);
                dibujo.drawLine(53, 48, 61, 47);
                dibujo.dispose();
            }
        };
        Dimension medidaLogo = new Dimension(lado, lado);
        logo.setPreferredSize(medidaLogo);
        logo.setMaximumSize(medidaLogo);
        return logo;
    }

    private static JLabel tituloMarca(float tamano) {
        JLabel titulo = new JLabel("<html>Biblio<span style='color:#75D7B5'>Tech</span></html>");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, tamano));
        titulo.setForeground(Color.WHITE);
        return titulo;
    }

    private static JPanel panelFormularioAcceso(JTextField codigo, JPasswordField clave, JButton ingresar) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(FONDO);
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setOpaque(false);
        GridBagConstraints fila = new GridBagConstraints();
        fila.gridx = 0;
        fila.gridy = 0;
        fila.weightx = 1;
        fila.fill = GridBagConstraints.HORIZONTAL;
        fila.insets = new Insets(0, 0, 22, 0);

        JLabel encabezado = new JLabel("Inicio de sesión");
        encabezado.setFont(encabezado.getFont().deriveFont(Font.BOLD, 29f));
        encabezado.setForeground(AZUL_ACCESO);
        formulario.add(encabezado, fila);
        for (JTextField campo : new JTextField[]{codigo, clave}) {
            JLabel etiqueta = new JLabel(campo == codigo ? "Código" : "Contraseña");
            etiqueta.setLabelFor(campo);
            etiqueta.setFont(etiqueta.getFont().deriveFont(Font.BOLD, 14f));
            etiqueta.setForeground(AZUL_ACCESO);
            fila.gridy++;
            fila.insets = new Insets(0, 0, 7, 0);
            formulario.add(etiqueta, fila);

            campo.setFont(campo.getFont().deriveFont(16f));
            campo.setPreferredSize(new Dimension(300, 44));
            campo.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xB9C8D5)),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            fila.gridy++;
            fila.insets = new Insets(0, 0, 17, 0);
            formulario.add(campo, fila);
        }
        fila.gridy++;
        fila.insets = new Insets(6, 0, 0, 0);
        formulario.add(ingresar, fila);
        panel.add(formulario);
        return panel;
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
        JTabbedPane secciones = crearPestanas();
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
                        + " se guardó. Selecciónala y pulsa Generar clave de bibliotecario.\n" + ex.getMessage());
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

    private static JButton botonAzul(String texto) {
        return crearBoton(texto, false, false);
    }

    private static JButton crearBoton(String texto, boolean secundario, boolean peligro) {
        JButton boton = new JButton(texto);
        boton.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                ButtonModel modelo = boton.getModel();
                Color fondo = !modelo.isEnabled() ? FONDO
                        : peligro ? new Color(modelo.isRollover() ? 0xF8DBDC : 0xFFF0F1)
                        : secundario ? modelo.isSelected() || modelo.isRollover() ? SELECCION : Color.WHITE
                        : modelo.isArmed() ? new Color(0x0B1E30)
                        : modelo.isRollover() ? new Color(0x244963) : AZUL_ACCESO;
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(fondo);
                dibujo.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
                dibujo.setColor(boton.hasFocus() ? new Color(0x368F74) : BORDE);
                dibujo.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
                dibujo.dispose();
                super.paint(g, c);
            }

            @Override
            protected void paintText(Graphics g, AbstractButton b, Rectangle zona, String etiqueta) {
                g.setColor(!b.isEnabled() ? TEXTO_SECUNDARIO
                        : peligro ? new Color(0x94272D) : secundario ? AZUL_ACCESO : Color.WHITE);
                javax.swing.plaf.basic.BasicGraphicsUtils.drawStringUnderlineCharAt(
                        g, etiqueta, b.getDisplayedMnemonicIndex(), zona.x, zona.y + g.getFontMetrics().getAscent());
            }
        });
        boton.setOpaque(false);
        boton.setContentAreaFilled(false);
        boton.setRolloverEnabled(true);
        boton.setFont(boton.getFont().deriveFont(Font.BOLD, 13f));
        boton.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
        return boton;
    }

    private static JTabbedPane crearPestanas() {
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected Insets getTabInsets(int ubicacion, int indice) {
                return new Insets(10, 17, 10, 17);
            }

            @Override
            protected void paintTabBackground(Graphics g, int ubicacion, int indice,
                    int x, int y, int ancho, int alto, boolean activa) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(activa ? SELECCION : Color.WHITE);
                dibujo.fillRoundRect(x + 3, y + 2, ancho - 6, alto - 4, 12, 12);
                dibujo.setColor(activa ? new Color(0x368F74) : BORDE);
                dibujo.drawRoundRect(x + 3, y + 2, ancho - 6, alto - 4, 12, 12);
                dibujo.dispose();
            }

            @Override
            protected void paintTabBorder(Graphics g, int ubicacion, int indice,
                    int x, int y, int ancho, int alto, boolean activa) { }

            @Override
            protected void paintContentBorder(Graphics g, int ubicacion, int seleccion) { }
        });
        pestanas.setBackground(FONDO);
        pestanas.setForeground(AZUL_ACCESO);
        pestanas.setFont(pestanas.getFont().deriveFont(Font.BOLD, 14f));
        pestanas.setBorder(BorderFactory.createEmptyBorder(4, 14, 10, 14));
        return pestanas;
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
        JTabbedPane secciones = crearPestanas();
        secciones.addTab("Catálogo", tablaConsulta(0, new String[]{"Código", "Material", "Tipo", "Ejemplares", "Estado"}));
        secciones.addTab("Mis préstamos", tablaConsulta(1, new String[]{"Código material", "Material", "Vence", "Devolución", "Multa (S/)", "Estado"}));
        secciones.addTab("Mi deuda", tablaConsulta(2, new String[]{"Código material", "Material", "Fecha de devolución", "Multa original (S/)", "Estado"}));
        secciones.addTab("Mis solicitudes", tablaConsulta(3, new String[]{"Código material", "Material", "Fecha", "Estado"}));
        add(secciones, BorderLayout.CENTER);
    }

    private JPanel tablaConsulta(int vista, String[] columnas) {
        JTable tabla = crearTabla(columnas);
        JLabel mensaje = new JLabel(" ");
        JButton actualizar = crearBoton("Actualizar", true, false);
        actualizar.addActionListener(e -> cargarTabla(tabla, mensaje, vista));
        JPanel acciones = panelAcciones();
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
            JButton aprobar = botonAzul("Aprobar");
            JButton rechazar = crearBoton("Rechazar", false, true);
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
            JButton nuevo = botonAzul("Añadir bibliotecario");
            JButton clave = botonAzul("Generar clave de bibliotecario");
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
        pie.setBackground(FONDO);
        mensaje.setForeground(TEXTO_SECUNDARIO);
        mensaje.setBorder(BorderFactory.createEmptyBorder(5, 2, 0, 2));
        pie.add(acciones, BorderLayout.NORTH);
        pie.add(mensaje, BorderLayout.SOUTH);
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        panel.add(scrollTabla(tabla), BorderLayout.CENTER);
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

    private static JTable crearTabla(String[] columnas) {
        JTable tabla = new JTable(new javax.swing.table.DefaultTableModel(columnas, 0) {
            public boolean isCellEditable(int fila, int columna) { return false; }
        });
        tabla.setRowHeight(36);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(FONDO);
        tabla.setBackground(Color.WHITE);
        tabla.setForeground(AZUL_ACCESO);
        tabla.setSelectionBackground(SELECCION);
        tabla.setSelectionForeground(AZUL_ACCESO);
        tabla.setFont(tabla.getFont().deriveFont(14f));
        javax.swing.table.DefaultTableCellRenderer cabecera = new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccionado,
                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(t, valor, seleccionado, foco, fila, columna);
                setFont(t.getFont().deriveFont(Font.BOLD));
                setBorder(BorderFactory.createEmptyBorder(10, 9, 10, 9));
                return this;
            }
        };
        cabecera.setBackground(AZUL_ACCESO);
        cabecera.setForeground(Color.WHITE);
        tabla.getTableHeader().setDefaultRenderer(cabecera);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccionado,
                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(t, valor, seleccionado, foco, fila, columna);
                if (!seleccionado) setBackground(fila % 2 == 0 ? Color.WHITE : FONDO);
                if (!foco) setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 9));
                return this;
            }
        });
        tabla.getColumnModel().getColumn(columnas.length - 1)
                .setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccionado,
                    boolean foco, int fila, int columna) {
                JLabel etiqueta = (JLabel) super.getTableCellRendererComponent(t, valor, seleccionado, foco, fila, columna);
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

    private static JScrollPane scrollTabla(JTable tabla) {
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE));
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    private static JPanel panelAcciones() {
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        acciones.setBackground(FONDO);
        return acciones;
    }

    private void agregarEncabezado(String perfil, JButton... botones) {
        JPanel panelNorte = new JPanel(new BorderLayout(12, 8));
        panelNorte.setBackground(AZUL_ACCESO);
        panelNorte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, VERDE_LOGO),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        JPanel encabezado = new JPanel(new GridLayout(2, 1));
        encabezado.setOpaque(false);
        JPanel marca = new JPanel(new BorderLayout(10, 0));
        marca.setOpaque(false);
        marca.add(crearLogo(44), BorderLayout.WEST);
        marca.add(encabezado, BorderLayout.CENTER);
        JLabel titulo = tituloMarca(27f);
        JLabel subtitulo = new JLabel(perfil);
        subtitulo.setForeground(new Color(0xE4ECF6));
        encabezado.add(titulo);
        encabezado.add(subtitulo);
        panelNorte.add(marca, BorderLayout.WEST);
        JPanel herramientas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        herramientas.setOpaque(false);
        for (JButton boton : botones) herramientas.add(boton);
        panelNorte.add(herramientas, BorderLayout.CENTER);
        add(panelNorte, BorderLayout.NORTH);
    }

    private void createContents() {
        Listener listener = new Listener();
        btnGuardarDat = botonAzul("Respaldar DAT");
        btnExportarTxt = botonAzul("Exportar TXT");
        JButton claveAlumno = botonAzul("Generar clave de alumno");
        btnGuardarDat.addActionListener(listener);
        btnExportarTxt.addActionListener(listener);
        claveAlumno.addActionListener(e -> claveAlumno());
        agregarEncabezado("Bibliotecario", btnGuardarDat, btnExportarTxt, claveAlumno);
        JPanel panelOeste = new JPanel();
        panelOeste.setBackground(FONDO);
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
        btnAgregarMat = botonAzul("Registrar material");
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
        btnAgregarUsr = botonAzul("Registrar");
        btnPagarMulta = botonAzul("Pagar multa");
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
        btnDevolver = botonAzul("Registrar devolución");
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
        columna.setBackground(FONDO);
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
        panelCentro.setBackground(FONDO);
        panelCentro.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 12));
        JPanel panelBotones = panelAcciones();
        btnVerCatalogo = crearBoton("Catálogo", true, false);
        btnVerAlumnos = crearBoton("Alumnos", true, false);
        btnVerPrestamos = crearBoton("Préstamos", true, false);
        btnVerCatalogo.addActionListener(listener);
        btnVerAlumnos.addActionListener(listener);
        btnVerPrestamos.addActionListener(listener);
        panelBotones.add(btnVerCatalogo);
        panelBotones.add(btnVerAlumnos);
        panelBotones.add(btnVerPrestamos);
        JButton btnSolicitudes = crearBoton("Solicitudes", true, false);
        panelBotones.add(btnSolicitudes);
        btnSolicitudes.addActionListener(e -> {
            JPanel panel = tablaConsulta(4, new String[]{"N.º", "Alumno", "Material", "Fecha", "Estado"});
            panel.setPreferredSize(new Dimension(720, 340));
            JOptionPane.showMessageDialog(this, panel, "Solicitudes pendientes", JOptionPane.PLAIN_MESSAGE);
        });

        panelResultados = new JPanel(new BorderLayout());
        panelResultados.setBackground(FONDO);
        panelCentro.add(panelBotones, BorderLayout.NORTH);
        panelCentro.add(panelResultados, BorderLayout.CENTER);
        add(panelCentro, BorderLayout.CENTER);
    }

    private void separarFormulario(JPanel panel, String titulo) {
        panel.setBackground(Color.WHITE);
        javax.swing.border.TitledBorder borde = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDE, 1, true), titulo);
        borde.setTitleFont(panel.getFont().deriveFont(Font.BOLD, 15f));
        borde.setTitleColor(AZUL_ACCESO);
        panel.setBorder(BorderFactory.createCompoundBorder(borde,
                BorderFactory.createEmptyBorder(8, 9, 9, 9)));
        for (Component componente : panel.getComponents()) {
            if (componente instanceof JTextField campo) {
                campo.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE),
                        BorderFactory.createEmptyBorder(4, 7, 4, 7)));
                campo.setBackground(campo.isEditable() ? Color.WHITE : FONDO);
            } else if (componente instanceof JLabel etiqueta) {
                etiqueta.setForeground(AZUL_ACCESO);
            } else if (componente instanceof JPanel grupo) {
                grupo.setOpaque(false);
                for (Component opcion : grupo.getComponents()) {
                    if (opcion instanceof JRadioButton radio) radio.setOpaque(false);
                }
            }
        }
    }

    private JTable mostrarTabla(String[] columnas, java.util.ArrayList<Object[]> filas) {
        JTable tabla = crearTabla(columnas);
        javax.swing.table.DefaultTableModel modelo = (javax.swing.table.DefaultTableModel) tabla.getModel();
        for (Object[] fila : filas) modelo.addRow(fila);
        panelResultados.removeAll();
        panelResultados.add(scrollTabla(tabla), BorderLayout.CENTER);
        if ("Ejemplares".equals(columnas[3])) {
            JButton eliminar = crearBoton("Eliminar material", false, true);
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
            JPanel acciones = panelAcciones();
            acciones.add(actualizar);
            acciones.add(eliminar);
            panelResultados.add(acciones, BorderLayout.SOUTH);
        } else if ("Deuda (S/)".equals(columnas[3])) {
            JPanel acciones = panelAcciones();
            acciones.add(botonEliminarPersona(tabla, "Alumno", () -> {
                actualizarCodigoAlumno();
                if (respaldarCambio()) mostrarAlumnos();
            }));
            panelResultados.add(acciones, BorderLayout.SOUTH);
        }
        panelResultados.revalidate();
        panelResultados.repaint();
        return tabla;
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
        JButton boton = crearBoton(titulo, false, true);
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
        resaltarSeccion(btnVerCatalogo);
        java.util.ArrayList<Object[]> filas = new java.util.ArrayList<>();
        for (Material m : biblioteca.getMateriales()) {
            int ejemplares = m instanceof Libro ? ((Libro) m).getEjemplares() : (m.esDisponible() ? 1 : 0);
            filas.add(new Object[]{m.getCodigo(), m.getTitulo(), m instanceof Libro ? "Libro" : "Revista",
                    ejemplares, m.esDisponible() ? "Disponible" : "No disponible"});
        }
        mostrarTabla(new String[]{"Código", "Material", "Tipo", "Ejemplares", "Estado"}, filas);
    }

    private void mostrarAlumnos() {
        resaltarSeccion(btnVerAlumnos);
        java.util.ArrayList<Object[]> filas = new java.util.ArrayList<>();
        for (Alumno a : biblioteca.getAlumnos()) {
            filas.add(new Object[]{a.getCodigo(), a.getNombre(), a.getCarrera(), String.format("%.2f", a.getMultas()),
                    a.getMultas() > 0 ? "Pendiente" : "Sin deuda"});
        }
        mostrarTabla(new String[]{"Código", "Alumno", "Carrera", "Deuda (S/)", "Estado"}, filas);
    }

    private void mostrarPrestamos() {
        resaltarSeccion(btnVerPrestamos);
        java.util.List<Prestamo> prestamos = java.util.List.copyOf(biblioteca.getPrestamos());
        java.util.ArrayList<Object[]> filas = new java.util.ArrayList<>();
        for (Prestamo p : prestamos) {
            String estado = p.getFechaDevolucion() != null ? "Devuelto"
                    : (p.getFechaLimite().isBefore(java.time.LocalDate.now()) ? "Vencido" : "Activo");
            filas.add(new Object[]{p.getAlumno().getCodigo(), p.getMaterial().getCodigo(), p.getMaterial().getTitulo(), p.getFechaLimite(),
                    p.getFechaDevolucion(), String.format("%.2f", p.getMulta()), estado});
        }
        JTable tabla = mostrarTabla(new String[]{"Alumno", "Código material", "Material", "Vence", "Devolución", "Multa (S/)", "Estado"}, filas);
        JButton pagar = botonAzul("Pagar multa");
        JButton devolver = botonAzul("Registrar devolución");
        JLabel retrasoSeleccionado = new JLabel("Días de retraso: —");
        pagar.setEnabled(false);
        devolver.setEnabled(false);
        pagar.setToolTipText("Paga el saldo total del alumno seleccionado.");
        devolver.setToolTipText("Disponible para préstamos activos o vencidos.");
        tabla.getSelectionModel().addListSelectionListener(e -> {
            int fila = tabla.getSelectedRow();
            Prestamo seleccionado = fila < 0 ? null : prestamos.get(tabla.convertRowIndexToModel(fila));
            retrasoSeleccionado.setText("Días de retraso: "
                    + (seleccionado == null ? "—" : Long.toString(seleccionado.getDiasRetraso())));
            pagar.setEnabled(seleccionado != null && seleccionado.getAlumno().getMultas() > 0);
            devolver.setEnabled(seleccionado != null && seleccionado.estaActivo());
        });
        pagar.addActionListener(e -> actuarSobrePrestamo(tabla, prestamos, false));
        devolver.addActionListener(e -> actuarSobrePrestamo(tabla, prestamos, true));
        JPanel acciones = panelAcciones();
        acciones.add(pagar);
        acciones.add(devolver);
        acciones.add(retrasoSeleccionado);
        panelResultados.add(acciones, BorderLayout.SOUTH);
        panelResultados.revalidate();
        panelResultados.repaint();
    }

    private void resaltarSeccion(JButton activo) {
        btnVerCatalogo.setSelected(activo == btnVerCatalogo);
        btnVerAlumnos.setSelected(activo == btnVerAlumnos);
        btnVerPrestamos.setSelected(activo == btnVerPrestamos);
    }

    private void actuarSobrePrestamo(JTable tabla, java.util.List<Prestamo> prestamos, boolean devolucion) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) return;
        Prestamo prestamo = prestamos.get(tabla.convertRowIndexToModel(fila));
        Alumno alumno = prestamo.getAlumno();
        String titulo = devolucion ? "Registrar devolución" : "Pagar multa";
        String pregunta = devolucion
                ? "¿Registrar la devolución de " + prestamo.getMaterial().getTitulo()
                        + " para " + alumno.getCodigo() + "?"
                : "¿Registrar el pago del saldo total de " + alumno.getCodigo() + "?";
        if (JOptionPane.showConfirmDialog(this, pregunta, titulo,
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            String mensaje;
            if (devolucion) {
                double multa = base.devolver(prestamo);
                txtCodAluPrest.setText("");
                txtCodMatPrest.setText("");
                mensaje = String.format("Devuelto. Multa: S/ %.2f", multa);
            } else {
                base.pagar(alumno.getCodigo());
                mensaje = "Multas pagadas.";
            }
            if (respaldarCambio()) {
                mostrarPrestamos();
                JOptionPane.showMessageDialog(this, mensaje);
            }
        } catch (java.sql.SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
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
                if (respaldarCambio()) mostrarAlumnos();
                try {
                    entregarClave("Alumno", cod);
                } catch (java.sql.SQLException ex) {
                    JOptionPane.showMessageDialog(VentanaBiblioTech.this, "El alumno " + cod
                            + " se registró. Usa Generar clave de alumno para completar el alta.\n" + ex.getMessage());
                }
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
