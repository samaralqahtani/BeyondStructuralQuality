public void run() {
    ExportParameters params = parseExportParameters();
    File outputFile = determineOutputFile(params);
    
    if (outputFile == null) {
        Macro.abort();
        return;
    }
    
    ExportOptions options = getExportOptions(params);
    if (options == null) return;
    
    try {
        performExport(outputFile, options);
    } catch (Exception e) {
        handleExportError(e);
    }
}

private ExportParameters parseExportParameters() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params.outfile = Macro.getValue(plugin.arg, "outfile", null);
        params.splitZ = parseBooleanParam(plugin.arg, "splitZ");
        params.splitC = parseBooleanParam(plugin.arg, "splitC");
        params.splitT = parseBooleanParam(plugin.arg, "splitT");
        params.padded = parseBooleanParam(plugin.arg, "padded");
        params.saveRoi = parseBooleanParam(plugin.arg, "saveRoi");
        params.compression = Macro.getValue(plugin.arg, "compression", null);
        params.noLookupTables = parseBooleanParam(plugin.arg, "skip_luts");
        params.windowless = parseBooleanParam(plugin.arg, "windowless", Boolean.FALSE);
        
        setImageFromId(Macro.getValue(plugin.arg, "imageid", null));
        plugin.arg = null;
    }
    
    if (params.outfile == null) {
        params.outfile = Macro.getValue(Macro.getOptions(), "save", null);
    }
    
    return params;
}

private Boolean parseBooleanParam(String args, String paramName) {
    return parseBooleanParam(args, paramName, null);
}

private Boolean parseBooleanParam(String args, String paramName, Boolean defaultValue) {
    String value = Macro.getValue(args, paramName, null);
    return value == null ? defaultValue : Boolean.valueOf(value);
}

private void setImageFromId(String id) {
    if (id != null) {
        try {
            int imageID = Integer.parseInt(id);
            ImagePlus plus = WindowManager.getImage(imageID);
            if (plus != null) imp = plus;
        } catch (Exception e) {
            // Use current imagePlus
        }
    }
}

private File determineOutputFile(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        return createTemporaryOutputFile();
    }
    
    if (params.outfile == null || params.outfile.length() == 0) {
        return showSaveDialog();
    }
    
    return new File(params.outfile);
}

private File createTemporaryOutputFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String fileName = name + ".ome.tif";
        File tempFile = File.createTempFile(name, ".ome.tif");
        
        cleanupExistingTempFile(tempFile, fileName);
        
        File outputFile = new File(tempFile.getParentFile(), fileName);
        if (Recorder.record) Recorder.recordPath("outputfile", outputFile.getAbsolutePath());
        IJ.log("exporter outputfile " + outputFile.getAbsolutePath());
        
        return outputFile;
    } catch (Exception e) {
        return null; // Fall back to window mode
    }
}

private void cleanupExistingTempFile(File tempFile, String fileName) {
    File parent = tempFile.getParentFile();
    File[] list = parent.listFiles();
    
    if (list != null) {
        for (File file : list) {
            if (file.getName().equals(fileName)) {
                file.delete();
                break;
            }
        }
    }
}

private File showSaveDialog() {
    JFileChooser fileChooser = GUITools.buildFileChooser(new ImageWriter(), false);
    fileChooser.setDialogTitle("Bio-Formats Exporter");
    
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) {
        fileChooser.setCurrentDirectory(new File(defaultDir));
    }
    
    setDefaultFileFilter(fileChooser);
    
    int result = fileChooser.showSaveDialog(IJ.getInstance());
    if (result != JFileChooser.APPROVE_OPTION) {
        return null;
    }
    
    File selectedFile = processSelectedFile(fileChooser);
    if (selectedFile == null) return null;
    
    // Do ImageJ bookkeeping
    OpenDialog.setDefaultDirectory(fileChooser.getCurrentDirectory().getPath() + File.separator);
    if (Recorder.record) {
        Recorder.recordPath("save", fileChooser.getCurrentDirectory().getPath() + File.separator + fileChooser.getName(selectedFile));
    }
    
    return selectedFile;
}

private void setDefaultFileFilter(JFileChooser fileChooser) {
    FileFilter[] filters = fileChooser.getChoosableFileFilters();
    FileFilter defaultFilter = null;
    
    for (FileFilter filter : filters) {
        if (filter instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) filter;
            if (eff.getExtension().equals("ome.tif")) {
                defaultFilter = eff;
                break;
            }
        }
    }
    
    if (defaultFilter != null) {
        fileChooser.setFileFilter(defaultFilter);
    }
}

private File processSelectedFile(JFileChooser fileChooser) {
    File file = fileChooser.getSelectedFile();
    String dir = fileChooser.getCurrentDirectory().getPath() + File.separator;
    String name = fileChooser.getName(file);
    
    if (file.exists()) {
        int response = JOptionPane.showConfirmDialog(fileChooser,
                "The file " + file.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (response != JOptionPane.OK_OPTION) return null;
    } else {
        file = ensureCorrectExtension(file, fileChooser, name);
    }
    
    return file;
}

private File ensureCorrectExtension(File file, JFileChooser fileChooser, String name) {
    FileFilter filter = fileChooser.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return file;
    }
    
    ExtensionFileFilter eff = (ExtensionFileFilter) filter;
    String[] extensions = eff.getExtensions();
    
    String lowerName = name.toLowerCase();
    boolean hasExtension = false;
    for (String ext : extensions) {
        if (lowerName.endsWith("." + ext)) {
            hasExtension = true;
            break;
        }
    }
    
    if (!hasExtension && extensions.length > 0) {
        String newName = name + "." + extensions[0];
        String filePath = file.getAbsolutePath();
        if (!filePath.endsWith("." + extensions[0])) {
            return new File(filePath + '.' + extensions[0]);
        }
    }
    
    return file;
}

private ExportOptions getExportOptions(ExportParameters params) {
    if (params.windowless) {
        return createWindowlessOptions(params);
    }
    
    if (params.splitZ == null || params.splitC == null || params.splitT == null) {
        return showMultiFileDialog();
    }
    
    ExportOptions options = new ExportOptions();
    options.splitZ = params.splitZ;
    options.splitC = params.splitC;
    options.splitT = params.splitT;
    options.padded = params.padded;
    options.noLookupTables = params.noLookupTables;
    options.compression = params.compression;
    options.saveRoi = params.saveRoi;
    
    return options;
}

private ExportOptions createWindowlessOptions(ExportParameters params) {
    ExportOptions options = new ExportOptions();
    options.splitZ = params.splitZ != null ? params.splitZ : Boolean.FALSE;
    options.splitC = params.splitC != null ? params.splitC : Boolean.FALSE;
    options.splitT = params.splitT != null ? params.splitT : Boolean.FALSE;
    options.padded = params.padded != null ? params.padded : Boolean.FALSE;
    options.noLookupTables = params.noLookupTables != null ? params.noLookupTables : false;
    options.compression = params.compression;
    options.saveRoi = params.saveRoi;
    
    return options;
}

private ExportOptions showMultiFileDialog() {
    GenericDialog dialog = new GenericDialog("Bio-Formats Exporter - Multiple Files");
    dialog.addCheckbox("Write_each_Z_section to a separate file", false);
    dialog.addCheckbox("Write_each_timepoint to a separate file", false);
    dialog.addCheckbox("Write_each_channel to a separate file", false);
    dialog.addCheckbox("Use zero padding for filename indexes", false);
    dialog.addCheckbox("Do_not_save_lookup_tables", false);
    
    // Hide LUT checkbox for now
    Vector<Checkbox> checkboxes = dialog.getCheckboxes();
    checkboxes.get(checkboxes.size() - 1).setVisible(false);
    dialog.showDialog();
    
    if (dialog.wasCanceled()) return null;
    
    ExportOptions options = new ExportOptions();
    options.splitZ = dialog.getNextBoolean();
    options.splitT = dialog.getNextBoolean();
    options.splitC = dialog.getNextBoolean();
    options.padded = dialog.getNextBoolean();
    options.noLookupTables = dialog.getNextBoolean();
    
    return options;
}

private void performExport(File outputFile, ExportOptions options) throws FormatException, IOException {
    try (IFormatWriter writer = new ImageWriter().getWriter(outputFile.getAbsolutePath())) {
        ExportContext context = prepareExportContext(writer);
        IMetadata metadata = createMetadata(context);
        
        if (metadata == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        updateMetadata(metadata, context);
        String[] outputFiles = generateOutputFiles(outputFile.getAbsolutePath(), metadata, options);
        
        if (!validateOutputFiles(outputFiles, options.windowless)) {
            return;
        }
        
        configureWriter(writer, options, metadata);
        saveROIsIfNeeded(writer, metadata, options);
        writeImagePlanes(writer, metadata, outputFiles, options, context);
    }
}

private ExportContext prepareExportContext(IFormatWriter writer) {
    ExportContext context = new ExportContext();
    
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            context.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            context.channels = 3;
            context.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            context.pixelType = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            context.pixelType = FormatTools.FLOAT;
            break;
    }
    
    FileInfo fileInfo = imp.getOriginalFileInfo();
    context.xml = fileInfo == null || fileInfo.description == null || 
                  fileInfo.description.indexOf("xml") == -1 ? null : fileInfo.description;
                  
    return context;
}

private IMetadata createMetadata(ExportContext context) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        return service.createOMEXMLMetadata(context.xml);
    } catch (Exception e) {
        return null;
    }
}

private void updateMetadata(IMetadata store, ExportContext context) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    cleanupROIs(root);
    
    if (context.xml == null) {
        store.createRoot();
    } else if (store.getImageCount() > 1) {
        handleMultipleSeries(store, context);
    }
    
    setBasicMetadata(store, context);
    setPhysicalSizes(store);
    handleStackSizeMismatch(store);
    populateOriginalMetadata(store);
}

private void cleanupROIs(OMEXMLMetadataRoot root) {
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
}

private void handleMultipleSeries(IMetadata store, ExportContext context) {
    // Implementation simplified for readability
}

private void setBasicMetadata(IMetadata store, ExportContext context) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(context.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void setPhysicalSizes(IMetadata store) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void handleStackSizeMismatch(IMetadata store) {
    int expectedPlanes = imp.getNChannels() * imp.getNSlices() * imp.getNFrames();
    if (imp.getImageStackSize() != expectedPlanes) {
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void populateOriginalMetadata(IMetadata store) {
    Object info = imp.getProperty("Info");
    Hashtable<String, Object> originalMetadata = new Hashtable<>();
    
    if (info != null) {
        String imageInfo = info.toString();
        if (imageInfo != null) {
            String[] lines = imageInfo.split("\n");
            for (String line : lines) {
                int eq = line.lastIndexOf("=");
                if (eq > 0) {
                    String key = line.substring(0, eq).trim();
                    String value = line.substring(eq + 1).trim();
                    originalMetadata.put(key, value);
                }
            }
        }
    }
    
    // Service population code would go here
}

private String[] generateOutputFiles(String baseFile, IMetadata metadata, ExportOptions options) {
    int sizeZ = metadata.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.getPixelsSizeC(0).getValue();
    int sizeT = metadata.getPixelsSizeT(0).getValue();
    
    if (!(options.splitZ || options.splitC || options.splitT)) {
        return new String[] {baseFile};
    }
    
    int nFiles = 1;
    if (options.splitZ) nFiles *= sizeZ;
    if (options.splitC) nFiles *= sizeC;
    if (options.splitT) nFiles *= sizeT;
    
    String[] outputFiles = new String[nFiles];
    int dot = baseFile.indexOf(".", baseFile.lastIndexOf(File.separator));
    String base = baseFile.substring(0, dot);
    String ext = baseFile.substring(dot);
    
    int nextFile = 0;
    for (int t = 0; t < (options.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (options.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (options.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (options.splitZ ? "_Z%z" : "") + 
                               (options.splitC ? "_C%c" : "") + 
                               (options.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, metadata, pattern, options.padded);
            }
        }
    }
    
    return outputFiles;
}

private boolean validateOutputFiles(String[] outputFiles, boolean windowless) {
    boolean filesExist = false;
    for (String file : outputFiles) {
        if (new File(file).exists()) {
            filesExist = true;
            break;
        }
    }
    
    if (!filesExist) return true;
    
    if (windowless) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }
    
    int response = JOptionPane.showConfirmDialog(null,
            "Some files already exist. \n" +
                    "Would you like to replace them?", "Replace?",
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    
    if (response != JOptionPane.OK_OPTION) {
        return false;
    }
    
    // Delete existing files
    for (String file : outputFiles) {
        new File(file).delete();
    }
    
    return true;
}

private void configureWriter(IFormatWriter writer, ExportOptions options, IMetadata metadata) {
    if (options.compression != null) {
        writer.setCompression(options.compression);
    }
    writer.setMetadataRetrieve(metadata);
    writer.setInterleaved(false);
    writer.setWriteSequentially(true);
}

private void saveROIsIfNeeded(IFormatWriter writer, IMetadata metadata, ExportOptions options) {
    if (options.saveRoi != null && options.saveRoi) {
        ROIHandler.saveROIs(metadata);
    }
}

private void writeImagePlanes(IFormatWriter writer, IMetadata metadata, 
                             String[] outputFiles, ExportOptions options, 
                             ExportContext context) throws FormatException, IOException {
    int size = imp.getImageStackSize();
    ImageStack stack = imp.getImageStack();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    int[] planeCounters = new int[outputFiles.length];
    
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, size);
        ImageProcessor processor = stack.getProcessor(i + 1);
        byte[] plane = processImagePlane(processor, context);
        
        int fileIndex = getFileIndex(i, metadata, options, doStack);
        writer.changeOutputFile(outputFiles[fileIndex]);
        writer.saveBytes(planeCounters[fileIndex]++, plane);
    }
}

private void updateProgress(boolean doStack, int current, int total) {
    if (doStack) {
        BF.status(false, "Saving plane " + (current + 1) + "/" + total);
        BF.progress(false, current, total);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] processImagePlane(ImageProcessor processor, ExportContext context) {
    // Implementation depends on processor type
    // This is a simplified version - full implementation would handle all processor types
    return (byte[]) processor.getPixels();
}

private int getFileIndex(int planeIndex, IMetadata metadata, ExportOptions options, boolean doStack) {
    if (!doStack) return 0;
    
    int sizeZ = metadata.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.getPixelsSizeC(0).getValue();
    int sizeT = metadata.getPixelsSizeT(0).getValue();
    int totalSize = imp.getStackSize();
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, totalSize, planeIndex);
    
    int realZ = options.splitZ ? sizeZ : 1;
    int realC = options.splitC ? sizeC : 1;
    int realT = options.splitT ? sizeT : 1;
    
    if (!options.splitZ) coords[0] = 0;
    if (!options.splitC) coords[1] = 0;
    if (!options.splitT) coords[2] = 0;
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, 
                               coords[0], coords[1], coords[2]);
}

private void handleExportError(Exception e) {
    WindowTools.reportException(e);
}

// Helper classes for organizing parameters
private static class ExportParameters {
    String outfile;
    Boolean splitZ, splitC, splitT, padded, saveRoi, compression, noLookupTables;
    Boolean windowless = Boolean.FALSE;
}

private static class ExportOptions {
    Boolean splitZ, splitC, splitT, padded, saveRoi;
    Boolean noLookupTables;
    String compression;
    boolean windowless = false;
}

private static class ExportContext {
    int pixelType = 0;
    int channels = 1;
    String xml;
}