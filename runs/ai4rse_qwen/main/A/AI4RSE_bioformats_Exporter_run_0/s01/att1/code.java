public void run() {
    ExportParameters params = parseParameters();
    if (params == null) return;
    
    File outputFile = getOutputFile(params);
    if (outputFile == null) return;
    
    SplitOptions splitOptions = getSplitOptions(params);
    if (splitOptions == null) return;
    
    try {
        performExport(outputFile, params, splitOptions);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseParameters() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        parseMacroArguments(params);
        plugin.arg = null;
    }
    
    if (params.outfile == null) {
        params.outfile = parseOptionsFromMacro();
    }
    
    return params;
}

private void parseMacroArguments(ExportParameters params) {
    params.outfile = Macro.getValue(plugin.arg, "outfile", null);
    
    String z = Macro.getValue(plugin.arg, "splitZ", null);
    String c = Macro.getValue(plugin.arg, "splitC", null);
    String t = Macro.getValue(plugin.arg, "splitT", null);
    String zeroPad = Macro.getValue(plugin.arg, "padded", null);
    String sr = Macro.getValue(plugin.arg, "saveRoi", null);
    params.compression = Macro.getValue(plugin.arg, "compression", null);
    String id = Macro.getValue(plugin.arg, "imageid", null);
    
    params.splitZ = z == null ? null : Boolean.valueOf(z);
    params.splitC = c == null ? null : Boolean.valueOf(c);
    params.splitT = t == null ? null : Boolean.valueOf(t);
    params.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
    params.saveRoi = sr == null ? null : Boolean.valueOf(sr);
    
    updateImageFromId(id);
    
    String w = Macro.getValue(plugin.arg, "windowless", null);
    if (w != null) {
        params.windowless = Boolean.valueOf(w);
    }
    
    String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
    params.noLookupTables = Boolean.valueOf(lut);
}

private void updateImageFromId(String id) {
    if (id != null) {
        try {
            int imageID = Integer.parseInt(id);
            ImagePlus plus = WindowManager.getImage(imageID);
            if (plus != null) imp = plus;
        } catch (Exception e) {
            // nothing to do, we use the current imagePlus
        }
    }
}

private String parseOptionsFromMacro() {
    String options = Macro.getOptions();
    if (options != null) {
        String save = Macro.getValue(options, "save", null);
        if (save != null) return save;
    }
    return null;
}

private File getOutputFile(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        return createTemporaryFile();
    }
    
    if (params.outfile == null || params.outfile.length() == 0) {
        return showSaveDialog();
    }
    
    return new File(params.outfile);
}

private File createTemporaryFile() {
    File tmp = null;
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        File[] list = p.listFiles();
        
        if (list != null) {
            deleteExistingTempFile(list, n);
        }
        
        String outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        return new File(outfile);
    } catch (Exception e) {
        // fall back to window mode
        return null;
    } finally {
        if (tmp != null) tmp.delete();
    }
}

private void deleteExistingTempFile(File[] list, String fileName) {
    for (File file : list) {
        if (file.getName().equals(fileName)) {
            file.delete();
            break;
        }
    }
}

private File showSaveDialog() {
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));
    
    setDefaultFileFilter(fc);
    
    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }
    
    File f = fc.getSelectedFile();
    handleFileOverwrite(fc, f);
    handleFileNameExtension(fc, f);
    
    if (f == null) {
        Macro.abort();
        return null;
    }
    
    return f;
}

private void setDefaultFileFilter(JFileChooser fc) {
    FileFilter[] ff = fc.getChoosableFileFilters();
    FileFilter defaultFilter = null;
    for (FileFilter filter : ff) {
        if (filter instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) filter;
            if (eff.getExtension().equals("ome.tif")) {
                defaultFilter = eff;
                break;
            }
        }
    }
    if (defaultFilter != null) fc.setFileFilter(defaultFilter);
}

private void handleFileOverwrite(JFileChooser fc, File f) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) f = null;
    }
}

private void handleFileNameExtension(JFileChooser fc, File f) {
    FileFilter filter = fc.getFileFilter();
    if (filter instanceof ExtensionFileFilter) {
        ExtensionFileFilter eff = (ExtensionFileFilter) filter;
        String[] ext = eff.getExtensions();
        // Implementation would continue here...
    }
}

private SplitOptions getSplitOptions(ExportParameters params) {
    if (params.windowless) {
        return new SplitOptions(
            params.splitZ == null ? Boolean.FALSE : params.splitZ,
            params.splitC == null ? Boolean.FALSE : params.splitC,
            params.splitT == null ? Boolean.FALSE : params.splitT,
            params.padded == null ? Boolean.FALSE : params.padded,
            params.noLookupTables == null ? false : params.noLookupTables
        );
    }
    
    if (params.splitZ == null || params.splitC == null || params.splitT == null) {
        return showSplitOptionsDialog();
    }
    
    return new SplitOptions(params.splitZ, params.splitC, params.splitT, 
                           params.padded, params.noLookupTables);
}

private SplitOptions showSplitOptionsDialog() {
    GenericDialog multiFile = new GenericDialog("Bio-Formats Exporter - Multiple Files");
    multiFile.addCheckbox("Write_each_Z_section to a separate file", false);
    multiFile.addCheckbox("Write_each_timepoint to a separate file", false);
    multiFile.addCheckbox("Write_each_channel to a separate file", false);
    multiFile.addCheckbox("Use zero padding for filename indexes", false);
    multiFile.addCheckbox("Do_not_save_lookup_tables", false);
    
    // only allow LUTs to be turned off via macro for now
    Vector checkboxes = multiFile.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
    multiFile.showDialog();
    
    if (multiFile.wasCanceled()) return null;
    
    return new SplitOptions(
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean()
    );
}

private void performExport(File outputFile, ExportParameters params, SplitOptions splitOptions) 
        throws FormatException, IOException {
    String outfile = outputFile.getAbsolutePath();
    
    try (IFormatWriter w = new ImageWriter().getWriter(outfile)) {
        ExportContext context = prepareExportContext();
        IMetadata store = createMetadata(context);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        processMetadata(store, context);
        String[] outputFiles = generateOutputFiles(outfile, store, splitOptions);
        validateAndPrepareFiles(outputFiles, params.windowless);
        
        writeImageData(w, store, outputFiles, params, splitOptions);
    }
}

private ExportContext prepareExportContext() {
    int ptype = 0;
    int channels = 1;
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            ptype = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            channels = 3;
            ptype = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            ptype = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            ptype = FormatTools.FLOAT;
            break;
    }
    
    return new ExportContext(ptype, channels, imp.getTitle(), imp.getOriginalFileInfo());
}

private IMetadata createMetadata(ExportContext context) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        FileInfo fi = context.fileInfo;
        String xml = fi == null ? null : fi.description == null ? null :
            fi.description.indexOf("xml") == -1 ? null : fi.description;
        return service.createOMEXMLMetadata(xml);
    } catch (Exception e) {
        return null;
    }
}

private void processMetadata(IMetadata store, ExportContext context) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    clearROIs(root, store);
    
    if (context.fileInfo != null && context.fileInfo.description != null && 
        store.getImageCount() > 1) {
        adjustForMultipleSeries(store, context);
    }
    
    updateImageDimensions(store, context);
    updatePixelType(store, context.ptype);
}

private void clearROIs(OMEXMLMetadataRoot root, IMetadata store) {
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
}

private void adjustForMultipleSeries(IMetadata store, ExportContext context) {
    // Implementation for handling multiple series
    // This would contain the logic from the original complex section
}

private void updateImageDimensions(IMetadata store, ExportContext context) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(context.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void updatePixelType(IMetadata store, int ptype) {
    try {
        int originalType = -1;
        if (store.getPixelsType(0) != null) {
            originalType = FormatTools.pixelTypeFromString(
                store.getPixelsType(0).toString());
        }
        // Implementation continues...
    } catch (EnumerationException e) {
        // Handle exception
    }
}

private String[] generateOutputFiles(String outfile, IMetadata store, SplitOptions options) {
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    if (options.splitZ || options.splitC || options.splitT) {
        return generateSplitFiles(outfile, sizeZ, sizeC, sizeT, options, store);
    }
    
    return new String[] {outfile};
}

private String[] generateSplitFiles(String outfile, int sizeZ, int sizeC, int sizeT, 
                                   SplitOptions options, IMetadata store) {
    int nFiles = calculateNumberOfFiles(sizeZ, sizeC, sizeT, options);
    String[] outputFiles = new String[nFiles];
    
    int dot = outfile.indexOf(".", outfile.lastIndexOf(File.separator));
    String base = outfile.substring(0, dot);
    String ext = outfile.substring(dot);
    
    int nextFile = 0;
    for (int t = 0; t < (options.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (options.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (options.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, 
                                                sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (options.splitZ ? "_Z%z" : "") + 
                               (options.splitC ? "_C%c" : "") + 
                               (options.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, 
                                                                 options.padded);
            }
        }
    }
    
    return outputFiles;
}

private int calculateNumberOfFiles(int sizeZ, int sizeC, int sizeT, SplitOptions options) {
    int nFiles = 1;
    if (options.splitZ) nFiles *= sizeZ;
    if (options.splitC) nFiles *= sizeC;
    if (options.splitT) nFiles *= sizeT;
    return nFiles;
}

private void validateAndPrepareFiles(String[] outputFiles, boolean windowless) {
    boolean filesExist = checkFilesExist(outputFiles);
    if (filesExist) {
        handleExistingFiles(outputFiles, windowless);
    }
}

private boolean checkFilesExist(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            return true;
        }
    }
    return false;
}

private void handleExistingFiles(String[] outputFiles, boolean windowless) {
    if (!windowless) {
        int ret = JOptionPane.showConfirmDialog(null,
                "Some files already exist. \n" +
                        "Would you like to replace them?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) {
            return;
        }
        deleteExistingFiles(outputFiles);
    } else {
        IJ.error("Some files already exist; delete them and try again.");
    }
}

private void deleteExistingFiles(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
}

private void writeImageData(IFormatWriter w, IMetadata store, String[] outputFiles, 
                           ExportParameters params, SplitOptions splitOptions) 
        throws FormatException, IOException {
    // Main export logic implementation
    // This would contain the core writing logic from the original method
}

// Helper classes to encapsulate parameters
private static class ExportParameters {
    String outfile = null;
    Boolean splitZ = null;
    Boolean splitC = null;
    Boolean splitT = null;
    Boolean padded = null;
    Boolean saveRoi = null;
    String compression = null;
    Boolean noLookupTables = null;
    Boolean windowless = Boolean.FALSE;
}

private static class SplitOptions {
    final Boolean splitZ;
    final Boolean splitC;
    final Boolean splitT;
    final Boolean padded;
    final Boolean noLookupTables;
    
    SplitOptions(Boolean splitZ, Boolean splitC, Boolean splitT, 
                 Boolean padded, Boolean noLookupTables) {
        this.splitZ = splitZ;
        this.splitC = splitC;
        this.splitT = splitT;
        this.padded = padded;
        this.noLookupTables = noLookupTables;
    }
}

private static class ExportContext {
    final int ptype;
    final int channels;
    final String title;
    final FileInfo fileInfo;
    
    ExportContext(int ptype, int channels, String title, FileInfo fileInfo) {
        this.ptype = ptype;
        this.channels = channels;
        this.title = title;
        this.fileInfo = fileInfo;
    }
}