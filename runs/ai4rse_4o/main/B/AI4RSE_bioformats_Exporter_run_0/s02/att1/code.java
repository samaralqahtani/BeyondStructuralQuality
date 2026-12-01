public void run() {
    ExporterConfig config = parseArguments();
    if (config == null) return;

    String outfile = determineOutputFile(config);
    if (outfile == null) return;

    File outputFile = new File(outfile);
    if (!prepareOutputFile(outputFile, config)) return;

    IMetadata metadata = initializeMetadata(config, outfile);
    if (metadata == null) return;

    LUT[] luts = extractLUTs(config);
    configureMetadata(metadata, config, luts);

    String[] outputFiles = generateOutputFileNames(outfile, config, metadata);
    if (!validateOutputFiles(outputFiles, config)) return;

    writeImageData(outputFiles, config, metadata, luts);
}

private ExporterConfig parseArguments() {
    ExporterConfig config = new ExporterConfig();
    if (plugin.arg != null) {
        config.loadFromMacro(plugin.arg);
        plugin.arg = null;
    } else {
        config.loadFromMacro(Macro.getOptions());
    }
    return config;
}

private String determineOutputFile(ExporterConfig config) {
    if (config.windowless && (config.outfile == null || config.outfile.isEmpty())) {
        return createTemporaryOutputFile(config);
    }
    if (config.outfile == null || config.outfile.isEmpty()) {
        return promptForOutputFile();
    }
    return config.outfile;
}

private boolean prepareOutputFile(File outputFile, ExporterConfig config) {
    if (outputFile.exists() && !config.windowless) {
        int response = JOptionPane.showConfirmDialog(null,
                "The file " + outputFile.getName() + " already exists. Replace?",
                "Replace?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (response != JOptionPane.OK_OPTION) return false;
    }
    return true;
}

private IMetadata initializeMetadata(ExporterConfig config, String outfile) {
    try {
        OMEXMLService service = new ServiceFactory().getInstance(OMEXMLService.class);
        IMetadata metadata = service.createOMEXMLMetadata(null);
        configureInitialMetadata(metadata, config, outfile);
        return metadata;
    } catch (DependencyException | ServiceException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
}

private LUT[] extractLUTs(ExporterConfig config) {
    LUT[] luts = new LUT[config.imp.getNChannels()];
    if (config.imp instanceof CompositeImage) {
        CompositeImage composite = (CompositeImage) config.imp;
        for (int c = 0; c < config.imp.getNChannels(); c++) {
            luts[c] = composite.getChannelLut(c + 1);
        }
    }
    return luts;
}

private void configureMetadata(IMetadata metadata, ExporterConfig config, LUT[] luts) {
    MetadataConfigurer configurer = new MetadataConfigurer(metadata, config, luts);
    configurer.configure();
}

private String[] generateOutputFileNames(String outfile, ExporterConfig config, IMetadata metadata) {
    OutputFileGenerator generator = new OutputFileGenerator(outfile, config, metadata);
    return generator.generate();
}

private boolean validateOutputFiles(String[] outputFiles, ExporterConfig config) {
    for (String file : outputFiles) {
        if (new File(file).exists() && !config.windowless) {
            int response = JOptionPane.showConfirmDialog(null,
                    "Some files already exist. Replace?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (response != JOptionPane.OK_OPTION) return false;
        }
    }
    return true;
}

private void writeImageData(String[] outputFiles, ExporterConfig config, IMetadata metadata, LUT[] luts) {
    try (IFormatWriter writer = new ImageWriter().getWriter(outputFiles[0])) {
        writer.setMetadataRetrieve(metadata);
        writer.setCompression(config.compression);
        writer.setInterleaved(false);

        ImageDataWriter dataWriter = new ImageDataWriter(writer, config, metadata, luts);
        dataWriter.write(outputFiles);
    } catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}