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

    String[] outputFiles = generateOutputFileNames(config, outfile, metadata);
    if (!validateOutputFiles(outputFiles, config)) return;

    saveImage(config, metadata, outputFiles, luts);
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
        return createTemporaryFile(config);
    }
    if (config.outfile == null || config.outfile.isEmpty()) {
        return promptForOutputFile();
    }
    return config.outfile;
}

private String createTemporaryFile(ExporterConfig config) {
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
    fc.setCurrentDirectory(new File(OpenDialog.getDefaultDirectory()));

    FileFilter defaultFilter = getDefaultFileFilter(fc);
    if (defaultFilter != null) fc.setFileFilter(defaultFilter);

    if (fc.showSaveDialog(IJ.getInstance()) != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }

    File selectedFile = fc.getSelectedFile();
    if (!validateSelectedFile(fc, selectedFile)) return null;

    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(selectedFile);
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);

    return new File(dir, name).getAbsolutePath();
}

private FileFilter getDefaultFileFilter(JFileChooser fc) {
    for (FileFilter filter : fc.getChoosableFileFilters()) {
        if (filter instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) filter;
            if (eff.getExtension().equals("ome.tif")) {
                return eff;
            }
        }
    }
    return null;
}

private boolean validateSelectedFile(JFileChooser fc, File selectedFile) {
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
        configureMetadataRoot(metadata, config);
        return metadata;
    } catch (DependencyException | ServiceException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
}

private void configureMetadataRoot(IMetadata metadata, ExporterConfig config) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) metadata.getRoot();
    while (root.sizeOfROIList() > 0) {
        root.removeROI(root.getROI(0));
    }
    metadata.setRoot(root);
}

private LUT[] extractLUTs(ExporterConfig config) {
    LUT[] luts = new LUT[imp.getNChannels()];
    if (imp instanceof CompositeImage) {
        for (int c = 0; c < imp.getNChannels(); c++) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    return luts;
}

private void configureMetadata(IMetadata metadata, ExporterConfig config, LUT[] luts) {
    Calibration cal = imp.getCalibration();
    metadata.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    metadata.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    metadata.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    metadata.setPixelsTimeIncrement(FormatTools.getTime(cal.frameInterval, cal.getTimeUnit()), 0);
    metadata.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    metadata.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    metadata.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    metadata.setPixelsSizeC(new PositiveInteger(imp.getNChannels()), 0);
    metadata.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private String[] generateOutputFileNames(ExporterConfig config, String outfile, IMetadata metadata) {
    int sizeZ = metadata.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.getPixelsSizeC(0).getValue();
    int sizeT = metadata.getPixelsSizeT(0).getValue();

    if (!config.splitZ && !config.splitC && !config.splitT) {
        return new String[]{outfile};
    }

    int nFiles = (config.splitZ ? sizeZ : 1) * (config.splitC ? sizeC : 1) * (config.splitT ? sizeT : 1);
    String[] outputFiles = new String[nFiles];

    String base = outfile.substring(0, outfile.lastIndexOf('.'));
    String ext = outfile.substring(outfile.lastIndexOf('.'));

    int index = 0;
    for (int t = 0; t < (config.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (config.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (config.splitC ? sizeC : 1); c++) {
                outputFiles[index++] = String.format("%s_Z%d_C%d_T%d%s", base, z, c, t, ext);
            }
        }
    }
    return outputFiles;
}

private boolean validateOutputFiles(String[] outputFiles, ExporterConfig config) {
    for (String file : outputFiles) {
        if (new File(file).exists()) {
            if (!config.windowless) {
                int ret = JOptionPane.showConfirmDialog(null,
                        "Some files already exist. \n" +
                                "Would you like to replace them?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ret != JOptionPane.OK_OPTION) return false;
            } else {
                IJ.error("Some files already exist; delete them and try again.");
                return false;
            }
        }
    }
    return true;
}

private void saveImage(ExporterConfig config, IMetadata metadata, String[] outputFiles, LUT[] luts) {
    try (IFormatWriter writer = new ImageWriter().getWriter(outputFiles[0])) {
        writer.setMetadataRetrieve(metadata);
        writer.setCompression(config.compression);
        writer.setInterleaved(false);

        ImageStack stack = imp.getImageStack();
        for (int i = 0; i < stack.getSize(); i++) {
            ImageProcessor processor = stack.getProcessor(i + 1);
            byte[] plane = extractPlane(processor, config);
            writer.saveBytes(i, plane);
        }
    } catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}

private byte[] extractPlane(ImageProcessor processor, ExporterConfig config) {
    if (processor instanceof ByteProcessor) {
        return (byte[]) processor.getPixels();
    } else if (processor instanceof ShortProcessor) {
        return DataTools.shortsToBytes((short[]) processor.getPixels(), false);
    } else if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) processor.getPixels(), false);
    } else if (processor instanceof ColorProcessor) {
        byte[][] rgb = new byte[3][processor.getWidth() * processor.getHeight()];
        ((ColorProcessor) processor).getRGB(rgb[0], rgb[1], rgb[2]);
        byte[] plane = new byte[rgb[0].length * 3];
        System.arraycopy(rgb[0], 0, plane, 0, rgb[0].length);
        System.arraycopy(rgb[1], 0, plane, rgb[0].length, rgb[1].length);
        System.arraycopy(rgb[2], 0, plane, rgb[0].length + rgb[1].length, rgb[2].length);
        return plane;
    }
    return null;
}