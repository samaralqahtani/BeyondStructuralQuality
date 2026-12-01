public void run() {
    ExportParameters params = parseMacroArguments();
    params = handleWindowlessMode(params);
    params = getOutputFile(params);
    
    if (params.outfile == null) return;
    
    params = getSplitOptions(params);
    
    try {
        processAndExportImage(params);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseMacroArguments() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params = extractMacroValues(params);
        plugin.arg = null;
    }
    
    if (params.outfile == null) {
        params.outfile = Macro.getValue(Macro.getOptions(), "save", null);
    }
    
    return params;
}

private ExportParameters extractMacroValues(ExportParameters params) {
    String outfile = Macro.getValue(plugin.arg, "outfile", null);
    String z = Macro.getValue(plugin.arg, "splitZ", null);
    String c = Macro.getValue(plugin.arg, "splitC", null);
    String t = Macro.getValue(plugin.arg, "splitT", null);
    String zeroPad = Macro.getValue(plugin.arg, "padded", null);
    String sr = Macro.getValue(plugin.arg, "saveRoi", null);
    String compression = Macro.getValue(plugin.arg, "compression", null);
    String id = Macro.getValue(plugin.arg, "imageid", null);
    String w = Macro.getValue(plugin.arg, "windowless", null);
    String lut = Macro.getValue(plugin.arg, "skip_luts", "false");

    params.outfile = outfile;
    params.splitZ = z == null ? null : Boolean.valueOf(z);
    params.splitC = c == null ? null : Boolean.valueOf(c);
    params.splitT = t == null ? null : Boolean.valueOf(t);
    params.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
    params.saveRoi = sr == null ? null : Boolean.valueOf(sr);
    params.compression = compression;
    params.windowless = w != null ? Boolean.valueOf(w) : Boolean.FALSE;
    params.noLookupTables = Boolean.valueOf(lut);

    if (id != null) {
        updateImageFromId(id);
    }
    
    return params;
}

private void updateImageFromId(String id) {
    try {
        int imageID = Integer.parseInt(id);
        ImagePlus plus = WindowManager.getImage(imageID);
        if (plus != null) imp = plus;
    } catch (Exception e) {
        // Use current ImagePlus
    }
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
        
        cleanupExistingTempFiles(p, n);
        
        String outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        
        tmp.delete();
        return outfile;
    } catch (Exception e) {
        // Fall back to window mode
        return null;
    }
}

private void cleanupExistingTempFiles(File parentDir, String fileName) {
    File[] list = parentDir.listFiles();
    if (list != null) {
        for (File file : list) {
            if (file.getName().equals(fileName)) {
                file.delete();
                break;
            }
        }
    }
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile == null || params.outfile.length() == 0) {
        return showFileDialog(params);
    }
    return params;
}

private ExportParameters showFileDialog(ExportParameters params) {
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    setDefaultFileFilter(fc);
    
    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return params;
    }
    
    File selectedFile = fc.getSelectedFile();
    if (validateSelectedFile(selectedFile, fc)) {
        params.outfile = selectedFile.getAbsolutePath();
        params.selectedFile = selectedFile;
        updateRecorderAndDirectory(fc);
    } else {
        Macro.abort();
    }
    
    return params;
}

private void setDefaultFileFilter(JFileChooser fc) {
    FileFilter[] ff = fc.getChoosableFileFilters();
    FileFilter defaultFilter = null;
    for (int i = 0; i < ff.length; i++) {
        if (ff[i] instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) ff[i];
            if (i == 0 || eff.getExtension().equals("ome.tif")) {
                defaultFilter = eff;
                break;
            }
        }
    }
    if (defaultFilter != null) fc.setFileFilter(defaultFilter);
}

private boolean validateSelectedFile(File f, JFileChooser fc) {
    if (f.exists()) {
        return confirmFileReplacement(f, fc);
    } else {
        return ensureCorrectExtension(f, fc);
    }
}

private boolean confirmFileReplacement(File f, JFileChooser fc) {
    int ret = JOptionPane.showConfirmDialog(fc,
            "The file " + f.getName() + " already exists. \n" +
                    "Would you like to replace it?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    return ret == JOptionPane.OK_OPTION;
}

private boolean ensureCorrectExtension(File f, JFileChooser fc) {
    FileFilter filter = fc.getFileFilter();
    if (filter instanceof ExtensionFileFilter) {
        ExtensionFileFilter eff = (ExtensionFileFilter) filter;
        String[] ext = eff.getExtensions();
        String name = fc.getName(f);
        String lName = name.toLowerCase();
        
        boolean hasExtension = checkHasExtension(lName, ext);
        if (!hasExtension && ext.length > 0) {
            f = new File(f.getAbsolutePath() + '.' + ext[0]);
            if (f.exists()) {
                return confirmFileReplacement(f, fc);
            }
        }
    }
    return true;
}

private boolean checkHasExtension(String fileName, String[] extensions) {
    for (String ext : extensions) {
        if (fileName.endsWith("." + ext)) {
            return true;
        }
    }
    return false;
}

private void updateRecorderAndDirectory(JFileChooser fc) {
    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(fc.getSelectedFile());
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);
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
        return showSplitOptionsDialog(params);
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

private void processAndExportImage(ExportParameters params) throws FormatException, IOException {
    try (IFormatWriter writer = new ImageWriter().getWriter(params.outfile)) {
        ImageMetadata metadata = extractImageMetadata();
        IMetadata store = createMetadataStore(metadata.xml);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        prepareMetadata(store, metadata, params);
        String[] outputFiles = generateOutputFiles(params, store);
        
        if (validateOutputFiles(outputFiles, params)) {
            performExport(writer, store, outputFiles, params);
        }
    }
}

private ImageMetadata extractImageMetadata() {
    ImageMetadata metadata = new ImageMetadata();
    
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            metadata.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            metadata.channels = 3;
            metadata.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            metadata.pixelType = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            metadata.pixelType = FormatTools.FLOAT;
            break;
    }
    
    metadata.title = imp.getTitle();
    FileInfo fi = imp.getOriginalFileInfo();
    metadata.xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;
        
    return metadata;
}

private IMetadata createMetadataStore(String xml) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        return service.createOMEXMLMetadata(xml);
    } catch (DependencyException | ServiceException e) {
        return null;
    }
}

private void prepareMetadata(IMetadata store, ImageMetadata metadata, ExportParameters params) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    cleanupROIs(root);
    
    if (metadata.xml == null) {
        store.createRoot();
    } else if (store.getImageCount() > 1) {
        selectCorrectSeries(store, root, metadata);
    }
    
    updatePixelDimensions(store, metadata);
    updateChannelInformation(store, metadata, params);
    updateCalibrationInformation(store);
    handleStackSizeMismatch(store, params);
}

private void cleanupROIs(OMEXMLMetadataRoot root) {
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
}

private void selectCorrectSeries(IMetadata store, OMEXMLMetadataRoot root, ImageMetadata metadata) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(store, metadata);
    int series = selectBestSeries(matchingSeries);
    
    ome.xml.model.Image exportImage = root.getImage(series);
    List<ome.xml.model.Image> allImages = root.copyImageList();
    for (ome.xml.model.Image img : allImages) {
        if (!img.equals(exportImage)) {
            root.removeImage(img);
        }
    }
    store.setRoot(root);
}

private ArrayList<Integer> findMatchingSeries(IMetadata store, ImageMetadata metadata) {
    ArrayList<Integer> matchingSeries = new ArrayList<Integer>();
    for (int series = 0; series < store.getImageCount(); series++) {
        String type = store.getPixelsType(series).toString();
        int pixelType = FormatTools.pixelTypeFromString(type);
        if (pixelType == metadata.pixelType) {
            String imageName = store.getImageName(series);
            if (metadata.title.indexOf(imageName) >= 0) {
                matchingSeries.add(series);
            }
        }
    }
    return matchingSeries;
}

private int selectBestSeries(ArrayList<Integer> matchingSeries) {
    if (matchingSeries.size() > 1) {
        for (int i = 0; i < matchingSeries.size(); i++) {
            int index = matchingSeries.get(i);
            String name = store.getImageName(index);
            boolean valid = true;
            for (int j = 0; j < matchingSeries.size(); j++) {
                if (i != j) {
                    String compName = store.getImageName(matchingSeries.get(j));
                    if (compName.indexOf(name) >= 0) {
                        valid = false;
                        break;
                    }
                }
            }
            if (valid) {
                return index;
            }
        }
    } else if (matchingSeries.size() == 1) {
        return matchingSeries.get(0);
    }
    return 0;
}

private void updatePixelDimensions(IMetadata store, ImageMetadata metadata) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(metadata.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void updateChannelInformation(IMetadata store, ImageMetadata metadata, ExportParameters params) {
    LUT[] luts = new LUT[imp.getNChannels()];
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (c >= store.getChannelCount(0) || store.getChannelID(0, c) == null) {
            String lsid = MetadataTools.createLSID("Channel", 0, c);
            store.setChannelID(lsid, 0, c);
        }
        store.setChannelSamplesPerPixel(new PositiveInteger(metadata.channels), 0, c);

        if (imp instanceof CompositeImage) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    params.luts = luts;
}

private void updateCalibrationInformation(IMetadata store) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void handleStackSizeMismatch(IMetadata store, ExportParameters params) {
    if (imp.getImageStackSize() != imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        if (!params.windowless) {
            IJ.showMessageWithCancel("Bio-Formats Exporter Warning",
                    "The number of planes in the stack (" + imp.getImageStackSize() +
                    ") does not match the number of expected planes (" +
                    (imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) + ")." +
                    "\nIf you select 'OK', only " + imp.getImageStackSize() +
                    " planes will be exported. If you wish to export all of the " +
                    "planes,\nselect 'Cancel' and convert the Image5D window " +
                    "to a stack.");
        }
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private String[] generateOutputFiles(ExportParameters params, IMetadata store) {
    String[] outputFiles = new String[]{params.outfile};
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (params.splitZ || params.splitC || params.splitT) {
        int nFiles = calculateNumberOfFiles(params, sizeZ, sizeC, sizeT);
        outputFiles = new String[nFiles];
        populateOutputFileNames(params, store, outputFiles, sizeZ, sizeC, sizeT);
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

private void populateOutputFileNames(ExportParameters params, IMetadata store, 
                                   String[] outputFiles, int sizeZ, int sizeC, int sizeT) {
    int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
    String base = params.outfile.substring(0, dot);
    String ext = params.outfile.substring(dot);

    int nextFile = 0;
    for (int t = 0; t < (params.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (params.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (params.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (params.splitZ ? "_Z%z" : "") + 
                               (params.splitC ? "_C%c" : "") + (params.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, params.padded);
            }
        }
    }
}

private boolean validateOutputFiles(String[] outputFiles, ExportParameters params) {
    if (outputFiles.length > 1) {
        for (String outputFile : outputFiles) {
            if (new File(outputFile).exists()) {
                if (!params.windowless) {
                    return confirmMultipleFileReplacement(outputFiles);
                } else {
                    IJ.error("Some files already exist; delete them and try again.");
                    return false;
                }
            }
        }
    }
    return true;
}

private boolean confirmMultipleFileReplacement(String[] outputFiles) {
    int ret = JOptionPane.showConfirmDialog(null,
            "Some files already exist. \n" +
                    "Would you like to replace them?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    if (ret == JOptionPane.OK_OPTION) {
        for (String outputFile : outputFiles) {
            new File(outputFile).delete();
        }
        return true;
    }
    return false;
}

private void performExport(IFormatWriter writer, IMetadata store, 
                          String[] outputFiles, ExportParameters params) 
                          throws FormatException, IOException {
    writer.setMetadataRetrieve(store);
    // Implementation continues with actual export logic...
}

// Helper classes for cleaner parameter passing
private static class ExportParameters {
    String outfile;
    Boolean splitZ;
    Boolean splitC;
    Boolean splitT;
    Boolean padded;
    Boolean saveRoi;
    String compression;
    Boolean windowless;
    Boolean noLookupTables;
    boolean cancelled = false;
    File selectedFile;
    LUT[] luts;
}

private static class ImageMetadata {
    int pixelType = 0;
    int channels = 1;
    String title;
    String xml;
}