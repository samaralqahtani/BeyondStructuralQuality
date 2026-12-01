public void run() {
    ExporterConfig config = parseArguments();
    if (config == null) return;

    String outfile = determineOutputFile(config);
    if (outfile == null) return;

    File outputFile = prepareOutputFile(outfile, config.windowless);
    if (outputFile == null) return;

    ExportSettings exportSettings = determineExportSettings(config, outputFile);
    if (exportSettings == null) return;

    try (IFormatWriter writer = initializeWriter(outfile)) {
        IMetadata metadata = prepareMetadata(writer, exportSettings);
        if (metadata == null) return;

        configureWriter(writer, metadata, exportSettings);
        writeImage(writer, metadata, exportSettings);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExporterConfig parseArguments() {
    ExporterConfig config = new ExporterConfig();
    if (plugin.arg != null) {
        config.parseMacroArguments(plugin.arg);
        plugin.arg = null;
    }
    return config;
}

private String determineOutputFile(ExporterConfig config) {
    if (config.outfile == null) {
        config.outfile = Macro.getValue(Macro.getOptions(), "save", null);
    }
    if (config.windowless && (config.outfile == null || config.outfile.isEmpty())) {
        return createTemporaryOutputFile(config);
    }
    return config.outfile;
}

private String createTemporaryOutputFile(ExporterConfig config) {
    try {
        String name = removeExtension(imp.getTitle());
        File tempFile = File.createTempFile(name, ".ome.tif");
        String tempPath = tempFile.getAbsolutePath();
        tempFile.deleteOnExit();
        if (Recorder.record) Recorder.recordPath("outputfile", tempPath);
        IJ.log("Exporter output file: " + tempPath);
        return tempPath;
    } catch (IOException e) {
        IJ.error("Failed to create temporary output file.");
        return null;
    }
}

private File prepareOutputFile(String outfile, boolean windowless) {
    File outputFile = new File(outfile);
    if (!windowless && outputFile.exists()) {
        int ret = JOptionPane.showConfirmDialog(null,
                "The file " + outputFile.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) return null;
    }
    return outputFile;
}

private ExportSettings determineExportSettings(ExporterConfig config, File outputFile) {
    ExportSettings settings = new ExportSettings();
    settings.initialize(config, outputFile, imp);
    if (!settings.validate()) return null;
    return settings;
}

private IFormatWriter initializeWriter(String outfile) throws FormatException {
    IFormatWriter writer = new ImageWriter().getWriter(outfile);
    writer.setWriteSequentially(true);
    return writer;
}

private IMetadata prepareMetadata(IFormatWriter writer, ExportSettings settings) throws FormatException {
    OMEXMLService service = createOMEXMLService();
    if (service == null) return null;

    IMetadata metadata = service.createOMEXMLMetadata(settings.xml);
    if (metadata == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    MetadataPreparer preparer = new MetadataPreparer(metadata, settings);
    preparer.prepare();
    return metadata;
}

private OMEXMLService createOMEXMLService() {
    try {
        ServiceFactory factory = new ServiceFactory();
        return factory.getInstance(OMEXMLService.class);
    } catch (DependencyException | ServiceException e) {
        return null;
    }
}

private void configureWriter(IFormatWriter writer, IMetadata metadata, ExportSettings settings) throws FormatException {
    writer.setMetadataRetrieve(metadata);
    writer.setCompression(settings.compression);
    writer.setFramesPerSecond(settings.frameRate);
}

private void writeImage(IFormatWriter writer, IMetadata metadata, ExportSettings settings) throws FormatException, IOException {
    ImageWriterHelper helper = new ImageWriterHelper(writer, metadata, settings);
    helper.writeImage(imp);
}