public void run() {
    ExportParameters params = parseMacroArguments();
    params = handleWindowlessMode(params);
    params = getOutputFile(params);
    
    if (params.outfile == null) {
        return;
    }
    
    params = getSplitOptions(params);
    processAndExportImage(params);
}

private ExportParameters parseMacroArguments() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params.outfile = Macro.getValue(plugin.arg, "outfile", null);
        params.compression = Macro.getValue(plugin.arg, "compression", null);
        
        String z = Macro.getValue(plugin.arg, "splitZ", null);
        String c = Macro.getValue(plugin.arg, "splitC", null);
        String t = Macro.getValue(plugin.arg, "splitT", null);
        String zeroPad = Macro.getValue(plugin.arg, "padded", null);
        String sr = Macro.getValue(plugin.arg, "saveRoi", null);
        String id = Macro.getValue(plugin.arg, "imageid", null);
        
        params.splitZ = z == null ? null : Boolean.valueOf(z);
        params.splitC = c == null ? null : Boolean.valueOf(c);
        params.splitT = t == null ? null : Boolean.valueOf(t);
        params.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
        params.saveRoi = sr == null ? null : Boolean.valueOf(sr);
        
        setImageFromId(id);
        params.windowless = getWindowlessParam();
        params.noLookupTables = getNoLookupTablesParam();
        plugin.arg = null;
    }
    
    if (params.outfile == null) {
        params.outfile = getMacroOptionsSavePath();
    }
    
    return params;
}

private void setImageFromId(String id) {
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

private Boolean getWindowlessParam() {
    String w = Macro.getValue(plugin.arg, "windowless", null);
    return w != null ? Boolean.valueOf(w) : Boolean.FALSE;
}

private Boolean getNoLookupTablesParam() {
    String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
    return Boolean.valueOf(lut);
}

private String getMacroOptionsSavePath() {
    String options = Macro.getOptions();
    if (options != null) {
        String save = Macro.getValue(options, "save", null);
        if (save != null) return save;
    }
    return null;
}

private ExportParameters handleWindowlessMode(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        params.outfile = createTemporaryFile();
    }
    return params;
}

private String createTemporaryFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        File tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        File[] list = p.listFiles();
        
        // make sure we delete a previous tmp file with same name if any
        if (list != null) {
            File toDelete = null;
            for (int i = 0; i < list.length; i++) {
                if (list[i].getName().equals(n)) {
                    toDelete = list[i];
                    break;
                }
            }
            if (toDelete != null) {
                toDelete.delete();
            }
        }
        
        String outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        
        tmp.delete();
        return outfile;
    } catch (Exception e) {
        // fall back to window mode
        return null;
    }
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile == null || params.outfile.length() == 0) {
        FileSelectionResult result = showSaveDialog();
        if (result == null) {
            Macro.abort();
            params.outfile = null;
            return params;
        }
        params.outfile = result.filePath;
    }
    return params;
}

private FileSelectionResult showSaveDialog() {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    // set OME-TIFF as the default output format
    FileFilter[] ff = fc.getChoosableFileFilters();
    FileFilter defaultFilter = null;
    for (int i=0; i<ff.length; i++) {
        if (ff[i] instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) ff[i];
            if (i == 0 || eff.getExtension().equals("ome.tif")) {
                defaultFilter = eff;
                break;
            }
        }
    }
    if (defaultFilter != null) fc.setFileFilter(defaultFilter);

    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        return null;
    }
    
    File f = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(f);
    
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) f = null;
    } else {
        // ensure filename matches selected filter
        FileFilter filter = fc.getFileFilter();
        if (filter instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) filter;
            String[] ext = eff.getExtensions();
            String lName = name.toLowerCase();
            boolean hasExtension = false;
            for (int i=0; i<ext.length; i++) {
                if (lName.endsWith("." + ext[i])) {
                    hasExtension = true;
                    break;
                }
            }
            if (!hasExtension && ext.length > 0) {
                // append chosen extension
                name = name + "." + ext[0];
            }

            f = fc.getSelectedFile();
            String filePath = f.getAbsolutePath();
            if(!filePath.endsWith("." + ext[0])) {
                f = new File(filePath + '.' + ext[0]);
            }
            if (f.exists()) {
                int ret1 = JOptionPane.showConfirmDialog(fc,
                        "The file " + f.getName() + " already exists. \n" +
                                "Would you like to replace it?", "Replace?",
                                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ret1 != JOptionPane.OK_OPTION) f = null;
            }
        }
    }
    
    if (f == null) return null;
    
    // do some ImageJ bookkeeping
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir+name);
    
    if (dir == null || name == null) return null;
    return new FileSelectionResult(new File(dir, name).getAbsolutePath(), f);
}

private ExportParameters getSplitOptions(ExportParameters params) {
    if (params.windowless) {
        if (params.splitZ == null) params.splitZ = Boolean.FALSE;
        if (params.splitC == null) params.splitC = Boolean.FALSE;
        if (params.splitT == null) params.splitT = Boolean.FALSE;
        if (params.padded == null) params.padded = Boolean.FALSE;
        if (params.noLookupTables == null) params.noLookupTables = false;
    }
    
    if (params.splitZ == null || params.splitC == null || params.splitT == null) {
        params = showSplitOptionsDialog(params);
    }
    
    return params;
}

private ExportParameters showSplitOptionsDialog(ExportParameters params) {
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

    params.splitZ = multiFile.getNextBoolean();
    params.splitT = multiFile.getNextBoolean();
    params.splitC = multiFile.getNextBoolean();
    params.padded = multiFile.getNextBoolean();
    params.noLookupTables = multiFile.getNextBoolean();
    
    if (multiFile.wasCanceled()) {
        params.cancelled = true;
    }
    
    return params;
}

private void processAndExportImage(ExportParameters params) {
    if (params.cancelled) return;
    
    try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
        ImageProcessingContext context = setupImageProcessingContext();
        IMetadata store = setupMetadata(context);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        cleanupAndSetupMetadata(store, context);
        String[] outputFiles = setupOutputFiles(params, store, w);
        
        if (!validateFileOverwrites(outputFiles, params.windowless)) {
            return;
        }
        
        writeImage(params, w, store, outputFiles, context);
    } catch (FormatException e) {
        WindowTools.reportException(e);
    } catch (IOException e) {
        WindowTools.reportException(e);
    }
}

private ImageProcessingContext setupImageProcessingContext() {
    ImageProcessingContext context = new ImageProcessingContext();
    context.ptype = getImagePixelType();
    context.channels = getImageChannels();
    context.title = imp.getTitle();
    return context;
}

private int getImagePixelType() {
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            return FormatTools.UINT8;
        case ImagePlus.COLOR_RGB:
            return FormatTools.UINT8;
        case ImagePlus.GRAY16:
            return FormatTools.UINT16;
        case ImagePlus.GRAY32:
            return FormatTools.FLOAT;
        default:
            return 0;
    }
}

private int getImageChannels() {
    return imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1;
}

private IMetadata setupMetadata(ImageProcessingContext context) {
    FileInfo fi = imp.getOriginalFileInfo();
    String xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;

    OMEXMLService service = null;
    IMetadata store = null;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(xml);
    } catch (DependencyException | ServiceException ignored) { }
    
    return store;
}

private void cleanupAndSetupMetadata(IMetadata store, ImageProcessingContext context) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
    
    // Additional metadata setup...
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(context.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private String[] setupOutputFiles(ExportParameters params, IMetadata store, IFormatWriter w) {
    String[] outputFiles = new String[] {params.outfile};
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (params.splitZ || params.splitC || params.splitT) {
        int nFiles = calculateNumberOfFiles(params, sizeZ, sizeC, sizeT);
        outputFiles = new String[nFiles];
        generateOutputFilePaths(params, outputFiles, sizeZ, sizeC, sizeT);
    }

    if (!w.getFormat().startsWith("OME")) {
        adjustPixelsSizesForNonOME(store, params);
    }
    
    return outputFiles;
}

private int calculateNumberOfFiles(ExportParameters params, int sizeZ, int sizeC, int sizeT) {
    int nFiles = 1;
    if (params.splitZ) nFiles *= sizeZ;
    if (params.splitC) nFiles *= sizeC;
    if (params.splitT) nFiles *= sizeT;
    return nFiles;
}

private void generateOutputFilePaths(ExportParameters params, String[] outputFiles, 
                                   int sizeZ, int sizeC, int sizeT) {
    int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
    String base = params.outfile.substring(0, dot);
    String ext = params.outfile.substring(dot);

    int nextFile = 0;
    for (int t = 0; t < (params.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (params.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (params.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, 
                                                sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (params.splitZ ? "_Z%z" : "") + 
                               (params.splitC ? "_C%c" : "") + 
                               (params.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, 
                                                                 null, pattern, params.padded);
            }
        }
    }
}

private void adjustPixelsSizesForNonOME(IMetadata store, ExportParameters params) {
    if (params.splitZ) store.setPixelsSizeZ(new PositiveInteger(1), 0);
    if (params.splitC) store.setPixelsSizeC(new PositiveInteger(1), 0);
    if (params.splitT) store.setPixelsSizeT(new PositiveInteger(1), 0);
}

private boolean validateFileOverwrites(String[] outputFiles, boolean windowless) {
    boolean in = false;
    if (outputFiles.length > 1) {
        for (int i = 0; i < outputFiles.length; i++) {
            if (new File(outputFiles[i]).exists()) {
                if (!windowless) {
                    int ret1 = JOptionPane.showConfirmDialog(null,
                            "Some files already exist. \n" +
                                    "Would you like to replace them?", "Replace?",
                                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (ret1 != JOptionPane.OK_OPTION) {
                        return false;
                    }
                    // Delete the files overwrite does not correctly work
                    for (int j = 0; j < outputFiles.length; j++) {
                        new File(outputFiles[j]).delete();
                    }
                    return true;
                } else {
                    IJ.error("Some files already exist; delete them and try again.");
                    return false;
                }
            }
        }
    }
    return true;
}

private void writeImage(ExportParameters params, IFormatWriter w, IMetadata store, 
                       String[] outputFiles, ImageProcessingContext context) throws FormatException, IOException {
    // Implementation details for writing the actual image data
    // This would contain the core logic from the original method
}

// Helper classes for better organization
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
    boolean cancelled = false;
}

private static class FileSelectionResult {
    final String filePath;
    final File selectedFile;
    
    FileSelectionResult(String filePath, File selectedFile) {
        this.filePath = filePath;
        this.selectedFile = selectedFile;
    }
}

private static class ImageProcessingContext {
    int ptype;
    int channels;
    String title;
}