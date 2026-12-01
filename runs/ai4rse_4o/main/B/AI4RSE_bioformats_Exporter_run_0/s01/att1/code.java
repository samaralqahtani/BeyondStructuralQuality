public void run() {
    ExporterConfig config = parseArguments();
    if (config == null) return;

    String outfile = determineOutputFile(config);
    if (outfile == null) return;

    File outputFile = new File(outfile);
    if (!prepareOutputFile(outputFile, config)) return;

    IMetadata metadata = initializeMetadata(config, outfile);
    if (metadata == null) return;

    LUT[] luts = extractLUTs();
    configureMetadata(metadata, luts);

    String[] outputFiles = generateOutputFileNames(outfile, metadata, config);
    if (!validateOutputFiles(outputFiles, config)) return;

    writeImageData(outputFiles, metadata, luts, config);
}

private ExporterConfig parseArguments() {
    ExporterConfig config = new ExporterConfig();
    if (plugin.arg != null) {
        config.parseMacroArguments(plugin.arg);
        plugin.arg = null;
    }
    if (config.outfile == null) {
        config.outfile = Macro.getValue(Macro.getOptions(), "save", null);
    }
    return config;
}

private String determineOutputFile(ExporterConfig config) {
    if (config.windowless && (config.outfile == null || config.outfile.isEmpty())) {
        return createTemporaryFile();
    }
    if (config.outfile == null || config.outfile.isEmpty()) {
        return promptForOutputFile();
    }
    return config.outfile;
}

private String createTemporaryFile() {
    try {
        String name = removeExtension(imp.getTitle());
        File tmp = File.createTempFile(name, ".ome.tif");
        deleteExistingTempFile(tmp);
        String outfile = new File(tmp.getParentFile(), name + ".ome.tif").getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        return outfile;
    } catch (Exception e) {
        return null;
    }
}

private void deleteExistingTempFile(File tmp) {
    File[] list = tmp.getParentFile().listFiles();
    if (list != null) {
        for (File file : list) {
            if (file.getName().equals(tmp.getName())) {
                file.delete();
                break;
            }
        }
    }
}

private String promptForOutputFile() {
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    setDefaultDirectory(fc);
    setDefaultFileFilter(fc);

    if (fc.showSaveDialog(IJ.getInstance()) != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }

    File selectedFile = fc.getSelectedFile();
    if (!validateSelectedFile(selectedFile, fc)) return null;

    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(selectedFile);
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);

    return new File(dir, name).getAbsolutePath();
}

private void setDefaultDirectory(JFileChooser fc) {
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));
}

private void setDefaultFileFilter(JFileChooser fc) {
    FileFilter[] filters = fc.getChoosableFileFilters();
    for (FileFilter filter : filters) {
        if (filter instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) filter;
            if (eff.getExtension().equals("ome.tif")) {
                fc.setFileFilter(eff);
                break;
            }
        }
    }
}

private boolean validateSelectedFile(File selectedFile, JFileChooser fc) {
    if (selectedFile.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + selectedFile.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret == JOptionPane.OK_OPTION;
    }
    return true;
}

private boolean prepareOutputFile(File outputFile, ExporterConfig config) {
    if (outputFile.exists() && !config.windowless) {
        int ret = JOptionPane.showConfirmDialog(null,
                "The file " + outputFile.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) return false;
        outputFile.delete();
    }
    return true;
}

private IMetadata initializeMetadata(ExporterConfig config, String outfile) {
    try {
        OMEXMLService service = new ServiceFactory().getInstance(OMEXMLService.class);
        IMetadata metadata = service.createOMEXMLMetadata(null);
        configureMetadataBasics(metadata, outfile);
        return metadata;
    } catch (Exception e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
}

private void configureMetadataBasics(IMetadata metadata, String outfile) {
    metadata.createRoot();
    metadata.setImageID(MetadataTools.createLSID("Image", 0), 0);
    metadata.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    metadata.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    metadata.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    metadata.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    metadata.setPixelsSizeC(new PositiveInteger(imp.getNChannels()), 0);
    metadata.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private LUT[] extractLUTs() {
    LUT[] luts = new LUT[imp.getNChannels()];
    if (imp instanceof CompositeImage) {
        for (int c = 0; c < imp.getNChannels(); c++) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    return luts;
}

private void configureMetadata(IMetadata metadata, LUT[] luts) {
    // Additional metadata configuration logic
}

private String[] generateOutputFileNames(String outfile, IMetadata metadata, ExporterConfig config) {
    // Logic to generate output file names based on splitting options
    return new String[]{outfile};
}

private boolean validateOutputFiles(String[] outputFiles, ExporterConfig config) {
    for (String file : outputFiles) {
        if (new File(file).exists() && !config.windowless) {
            int ret = JOptionPane.showConfirmDialog(null,
                    "Some files already exist. \n" +
                            "Would you like to replace them?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret != JOptionPane.OK_OPTION) return false;
        }
    }
    return true;
}

private void writeImageData(String[] outputFiles, IMetadata metadata, LUT[] luts, ExporterConfig config) {
    try (IFormatWriter writer = new ImageWriter().getWriter(outputFiles[0])) {
        writer.setMetadataRetrieve(metadata);
        writer.setCompression(config.compression);
        // Logic to write image data
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}