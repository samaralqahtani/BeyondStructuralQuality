public void run() {
    ExporterConfig config = parseArguments();
    if (config == null) return;

    String outfile = determineOutputFile(config);
    if (outfile == null) return;

    File outputFile = prepareOutputFile(outfile, config.windowless);
    if (outputFile == null) return;

    configureExportOptions(config);

    try (IFormatWriter writer = initializeWriter(outfile, config)) {
        if (writer == null) return;

        IMetadata metadata = prepareMetadata(writer, config);
        if (metadata == null) return;

        writer.setMetadataRetrieve(metadata);
        processAndSaveImage(writer, config, outputFile);
    } catch (FormatException | IOException e) {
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
    if (!windowless && outputFile.exists()) {
        int ret = JOptionPane.showConfirmDialog(null,
                "The file " + outputFile.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) return null;
        outputFile.delete();
    }
    return outputFile;
}

private void configureExportOptions(ExporterConfig config) {
    if (config.splitZ == null || config.splitC == null || config.splitT == null) {
        promptForExportOptions(config);
    }
}

private IFormatWriter initializeWriter(String outfile, ExporterConfig config) throws FormatException, IOException {
    IFormatWriter writer = new ImageWriter().getWriter(outfile);
    writer.setWriteSequentially(true);
    writer.setCompression(config.compression);
    return writer;
}

private IMetadata prepareMetadata(IFormatWriter writer, ExporterConfig config) {
    try {
        OMEXMLService service = new ServiceFactory().getInstance(OMEXMLService.class);
        IMetadata metadata = service.createOMEXMLMetadata();
        populateMetadata(metadata, config);
        return metadata;
    } catch (DependencyException | ServiceException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
}

private void processAndSaveImage(IFormatWriter writer, ExporterConfig config, File outputFile) throws FormatException, IOException {
    ImageStack stack = imp.getImageStack();
    int size = stack.getSize();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;

    for (int i = start; i < end; i++) {
        ImageProcessor processor = stack.getProcessor(i + 1);
        byte[] plane = extractPlaneData(processor, config);
        writer.saveBytes(i, plane);
    }
    writer.close();
}

private byte[] extractPlaneData(ImageProcessor processor, ExporterConfig config) {
    if (processor instanceof ByteProcessor) {
        return (byte[]) processor.getPixels();
    } else if (processor instanceof ShortProcessor) {
        return DataTools.shortsToBytes((short[]) processor.getPixels(), config.littleEndian);
    } else if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) processor.getPixels(), config.littleEndian);
    } else if (processor instanceof ColorProcessor) {
        return extractColorPlaneData((ColorProcessor) processor);
    }
    return null;
}

private byte[] extractColorPlaneData(ColorProcessor processor) {
    int width = processor.getWidth();
    int height = processor.getHeight();
    byte[][] rgb = new byte[3][width * height];
    processor.getRGB(rgb[0], rgb[1], rgb[2]);
    byte[] plane = new byte[3 * width * height];
    System.arraycopy(rgb[0], 0, plane, 0, width * height);
    System.arraycopy(rgb[1], 0, plane, width * height, width * height);
    System.arraycopy(rgb[2], 0, plane, 2 * width * height, width * height);
    return plane;
}

private void populateMetadata(IMetadata metadata, ExporterConfig config) {
    metadata.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    metadata.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    metadata.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    metadata.setPixelsSizeC(new PositiveInteger(imp.getNChannels()), 0);
    metadata.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
    metadata.setPixelsType(PixelType.fromString(FormatTools.getPixelTypeString(config.pixelType)), 0);
    metadata.setPixelsDimensionOrder(DimensionOrder.fromString("XYZCT"), 0);
}

private void promptForExportOptions(ExporterConfig config) {
    GenericDialog dialog = new GenericDialog("Bio-Formats Exporter - Multiple Files");
    dialog.addCheckbox("Write each Z section to a separate file", false);
    dialog.addCheckbox("Write each timepoint to a separate file", false);
    dialog.addCheckbox("Write each channel to a separate file", false);
    dialog.addCheckbox("Use zero padding for filename indexes", false);
    dialog.showDialog();

    if (dialog.wasCanceled()) return;

    config.splitZ = dialog.getNextBoolean();
    config.splitT = dialog.getNextBoolean();
    config.splitC = dialog.getNextBoolean();
    config.padded = dialog.getNextBoolean();
}

private String createTemporaryOutputFile() {
    try {
        File tempFile = File.createTempFile("temp", ".ome.tif");
        tempFile.deleteOnExit();
        return tempFile.getAbsolutePath();
    } catch (IOException e) {
        IJ.error("Failed to create temporary file.");
        return null;
    }
}