public void run() {
    ExportConfig config = parseArguments();
    if (config == null) return;

    String outfile = determineOutputFile(config);
    if (outfile == null) return;

    File outputFile = prepareOutputFile(outfile, config.windowless);
    if (outputFile == null) return;

    ExportOptions options = determineExportOptions(config, outputFile);
    if (options == null) return;

    try (IFormatWriter writer = initializeWriter(outfile, options)) {
        if (writer == null) return;

        IMetadata metadata = prepareMetadata(writer, options);
        if (metadata == null) return;

        writeImageData(writer, metadata, options);
    } catch (Exception e) {
        handleException(e);
    }
}

private ExportConfig parseArguments() {
    ExportConfig config = new ExportConfig();
    if (plugin.arg != null) {
        config.parseMacroArguments(plugin.arg);
        plugin.arg = null;
    }
    return config;
}

private String determineOutputFile(ExportConfig config) {
    String outfile = config.outfile;
    if (outfile == null) {
        outfile = Macro.getValue(Macro.getOptions(), "save", null);
    }
    if (config.windowless && (outfile == null || outfile.isEmpty())) {
        outfile = createTemporaryOutputFile();
    }
    return outfile;
}

private File prepareOutputFile(String outfile, boolean windowless) {
    File outputFile = new File(outfile);
    if (!windowless && outputFile.exists() && !confirmOverwrite(outputFile)) {
        return null;
    }
    return outputFile;
}

private ExportOptions determineExportOptions(ExportConfig config, File outputFile) {
    ExportOptions options = new ExportOptions();
    options.initializeFromConfig(config, outputFile);
    if (!options.validate()) {
        return null;
    }
    return options;
}

private IFormatWriter initializeWriter(String outfile, ExportOptions options) throws FormatException, IOException {
    IFormatWriter writer = new ImageWriter().getWriter(outfile);
    writer.setWriteSequentially(true);
    writer.setCompression(options.compression);
    writer.setMetadataRetrieve(options.metadata);
    return writer;
}

private IMetadata prepareMetadata(IFormatWriter writer, ExportOptions options) {
    try {
        OMEXMLService service = new ServiceFactory().getInstance(OMEXMLService.class);
        IMetadata metadata = service.createOMEXMLMetadata();
        options.populateMetadata(metadata, service);
        writer.setMetadataRetrieve(metadata);
        return metadata;
    } catch (Exception e) {
        IJ.error("Error preparing metadata: " + e.getMessage());
        return null;
    }
}

private void writeImageData(IFormatWriter writer, IMetadata metadata, ExportOptions options) throws FormatException, IOException {
    ImageStack stack = imp.getImageStack();
    for (int i = 0; i < stack.getSize(); i++) {
        ImageProcessor processor = stack.getProcessor(i + 1);
        byte[] plane = convertProcessorToBytes(processor, options);
        writer.saveBytes(i, plane);
    }
    writer.close();
}

private byte[] convertProcessorToBytes(ImageProcessor processor, ExportOptions options) {
    if (processor instanceof ByteProcessor) {
        return (byte[]) processor.getPixels();
    } else if (processor instanceof ShortProcessor) {
        return DataTools.shortsToBytes((short[]) processor.getPixels(), options.littleEndian);
    } else if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) processor.getPixels(), options.littleEndian);
    } else if (processor instanceof ColorProcessor) {
        return convertColorProcessorToBytes((ColorProcessor) processor);
    }
    throw new IllegalArgumentException("Unsupported processor type: " + processor.getClass());
}

private byte[] convertColorProcessorToBytes(ColorProcessor processor) {
    int size = processor.getWidth() * processor.getHeight();
    byte[] plane = new byte[size * 3];
    processor.getRGB(plane, 0, size);
    return plane;
}

private boolean confirmOverwrite(File file) {
    int response = JOptionPane.showConfirmDialog(null,
            "The file " + file.getName() + " already exists. Would you like to replace it?",
            "Replace?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    return response == JOptionPane.YES_OPTION;
}

private String createTemporaryOutputFile() {
    try {
        File tempFile = File.createTempFile("export", ".ome.tif");
        tempFile.deleteOnExit();
        return tempFile.getAbsolutePath();
    } catch (IOException e) {
        IJ.error("Error creating temporary file: " + e.getMessage());
        return null;
    }
}

private void handleException(Exception e) {
    IJ.error("An error occurred: " + e.getMessage());
    e.printStackTrace();
}