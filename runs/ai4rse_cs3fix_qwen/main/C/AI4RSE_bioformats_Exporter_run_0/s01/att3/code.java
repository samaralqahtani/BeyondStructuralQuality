public void run() {
    ExportParameters params = parseMacroArguments();
    params = handleWindowlessMode(params);
    params.outfile = getOutputFileName(params);
    
    if (shouldShowSplitOptions(params)) {
        params = showSplitOptionsDialog(params);
        if (params.wasCanceled) return;
    }
    
    try {
        processAndExportImage(params);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseMacroArguments() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params.outfile = Macro.getValue(plugin.arg, "outfile", null);
        params.splitZ = parseBooleanParam(plugin.arg, "splitZ");
        params.splitC = parseBooleanParam(plugin.arg, "splitC");
        params.splitT = parseBooleanParam(plugin.arg, "splitT");
        params.padded = parseBooleanParam(plugin.arg, "padded");
        params.saveRoi = parseBooleanParam(plugin.arg, "saveRoi");
        params.compression = Macro.getValue(plugin.arg, "compression", null);
        
        String id = Macro.getValue(plugin.arg, "imageid", null);
        if (id != null) {
            try {
                int imageID = Integer.parseInt(id);
                ImagePlus plus = WindowManager.getImage(imageID);
                if (plus != null) imp = plus;
            } catch (Exception e) {
                // nothing to do, we use the current imagePlus
            }
        }
        
        String w = Macro.getValue(plugin.arg, "windowless", null);
        if (w != null) {
            params.windowless = Boolean.valueOf(w);
        }
        
        String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
        params.noLookupTables = Boolean.valueOf(lut);
        plugin.arg = null;
    }
    
    if (params.outfile == null) {
        String options = Macro.getOptions();
        if (options != null) {
            String save = Macro.getValue(options, "save", null);
            if (save != null) params.outfile = save;
        }
    }
    
    return params;
}

private Boolean parseBooleanParam(String args, String paramName) {
    String value = Macro.getValue(args, paramName, null);
    return value == null ? null : Boolean.valueOf(value);
}

private ExportParameters handleWindowlessMode(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        params.outfile = createTemporaryFile();
    }
    return params;
}

private String createTemporaryFile() {
    File tmp = null;
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        File[] list = p.listFiles();
        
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
        return outfile;
    } catch (Exception e) {
        // fall back to window mode
        return null;
    } finally {
        if (tmp != null) tmp.delete();
    }
}

private String getOutputFileName(ExportParameters params) {
    if (params.outfile != null && params.outfile.length() > 0) {
        return params.outfile;
    }
    
    return showFileDialog();
}

private String showFileDialog() {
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
    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(f);
    
    if (handleFileExists(fc, f)) {
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir + name);
        return new File(dir, name).getAbsolutePath();
    }
    
    Macro.abort();
    return null;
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

private boolean handleFileExists(JFileChooser fc, File f) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret == JOptionPane.OK_OPTION;
    } else {
        return ensureFilenameMatchesFilter(fc, f);
    }
}

private boolean ensureFilenameMatchesFilter(JFileChooser fc, File f) {
    FileFilter filter = fc.getFileFilter();
    if (filter instanceof ExtensionFileFilter) {
        ExtensionFileFilter eff = (ExtensionFileFilter) filter;
        String[] ext = eff.getExtensions();
        String name = fc.getName(f);
        String lName = name.toLowerCase();
        boolean hasExtension = false;
        for (int i = 0; i < ext.length; i++) {
            if (lName.endsWith("." + ext[i])) {
                hasExtension = true;
                break;
            }
        }
        if (!hasExtension && ext.length > 0) {
            name = name + "." + ext[0];
        }
        
        String filePath = f.getAbsolutePath();
        if (!filePath.endsWith("." + ext[0])) {
            f = new File(filePath + '.' + ext[0]);
        }
        if (f.exists()) {
            int ret = JOptionPane.showConfirmDialog(fc,
                    "The file " + f.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            return ret == JOptionPane.OK_OPTION;
        }
    }
    return true;
}

private boolean shouldShowSplitOptions(ExportParameters params) {
    return params.splitZ == null || params.splitC == null || params.splitT == null;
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
    
    if (multiFile.wasCanceled()) {
        params.wasCanceled = true;
        return params;
    }
    
    params.splitZ = multiFile.getNextBoolean();
    params.splitT = multiFile.getNextBoolean();
    params.splitC = multiFile.getNextBoolean();
    params.padded = multiFile.getNextBoolean();
    params.noLookupTables = multiFile.getNextBoolean();
    
    return params;
}

private void processAndExportImage(ExportParameters params) throws FormatException, IOException {
    try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
        ImageMetadata metadata = extractImageMetadata();
        IMetadata store = createMetadataStore(metadata.xml);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        prepareMetadata(store, metadata);
        String[] outputFiles = generateOutputFiles(params, store);
        
        if (confirmOverwriteIfNeeded(params, outputFiles)) {
            writeImage(w, params, store, outputFiles);
        }
    }
}

private ImageMetadata extractImageMetadata() {
    ImageMetadata metadata = new ImageMetadata();
    
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            metadata.ptype = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            metadata.channels = 3;
            metadata.ptype = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            metadata.ptype = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            metadata.ptype = FormatTools.FLOAT;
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

private void prepareMetadata(IMetadata store, ImageMetadata metadata) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    cleanupROIs(root, store);
    
    if (metadata.xml == null) {
        store.createRoot();
    } else if (store.getImageCount() > 1) {
        handleMultipleSeries(store, metadata);
    }
    
    setBasicMetadata(store, metadata);
    setPhysicalMetadata(store);
    handleStackMismatch(store);
    populateOriginalMetadata(store);
    setFrameRate(store);
}

private void cleanupROIs(OMEXMLMetadataRoot root, IMetadata store) {
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
}

private void handleMultipleSeries(IMetadata store, ImageMetadata metadata) {
    ArrayList<Integer> matchingSeries = new ArrayList<>();
    for (int series = 0; series < store.getImageCount(); series++) {
        String type = store.getPixelsType(series).toString();
        int pixelType = FormatTools.pixelTypeFromString(type);
        if (pixelType == metadata.ptype) {
            String imageName = store.getImageName(series);
            if (metadata.title.indexOf(imageName) >= 0) {
                matchingSeries.add(series);
            }
        }
    }
    
    int series = selectSeries(matchingSeries, store);
    filterImages(root, store, series);
}

private int selectSeries(ArrayList<Integer> matchingSeries, IMetadata store) {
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

private void filterImages(OMEXMLMetadataRoot root, IMetadata store, int series) {
    ome.xml.model.Image exportImage = root.getImage(series);
    List<ome.xml.model.Image> allImages = root.copyImageList();
    for (ome.xml.model.Image img : allImages) {
        if (!img.equals(exportImage)) {
            root.removeImage(img);
        }
    }
    store.setRoot(root);
}

private void setBasicMetadata(IMetadata store, ImageMetadata metadata) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(metadata.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
    
    if (store.getImageID(0) == null) {
        store.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (store.getPixelsID(0) == null) {
        store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private void setPhysicalMetadata(IMetadata store) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void handleStackMismatch(IMetadata store) {
    if (imp.getImageStackSize() !=
            imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        // Implementation omitted for brevity
    }
}

private void populateOriginalMetadata(IMetadata store) {
    Object info = imp.getProperty("Info");
    Hashtable<String, Object> originalMetadata = new Hashtable<>();
    if (info != null) {
        // Implementation omitted for brevity
    }
}

private void setFrameRate(IMetadata store) {
    Calibration cal = imp.getCalibration();
    final int rate;
    if (cal.fps != 0.0) {
        rate = (int) cal.fps;
    } else if (cal.frameInterval != 0.0 && cal.getTimeUnit().equals("sec")) {
        rate = (int) (1.0 / cal.frameInterval);
    } else {
        rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
    }
    // Rate setting would happen in the writer
}

private String[] generateOutputFiles(ExportParameters params, IMetadata store) {
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    if (!(params.splitZ || params.splitC || params.splitT)) {
        return new String[]{params.outfile};
    }
    
    int nFiles = calculateNumberOfFiles(params, sizeZ, sizeC, sizeT);
    String[] outputFiles = new String[nFiles];
    
    int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
    String base = params.outfile.substring(0, dot);
    String ext = params.outfile.substring(dot);
    
    populateOutputFiles(outputFiles, params, sizeZ, sizeC, sizeT, base, ext, store);
    return outputFiles;
}

private int calculateNumberOfFiles(ExportParameters params, int sizeZ, int sizeC, int sizeT) {
    int nFiles = 1;
    if (params.splitZ) nFiles *= sizeZ;
    if (params.splitC) nFiles *= sizeC;
    if (params.splitT) nFiles *= sizeT;
    return nFiles;
}

private void populateOutputFiles(String[] outputFiles, ExportParameters params, 
        int sizeZ, int sizeC, int sizeT, String base, String ext, IMetadata store) {
    int nextFile = 0;
    for (int t = 0; t < (params.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (params.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (params.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (params.splitZ ? "_Z%z" : "") + 
                                 (params.splitC ? "_C%c" : "") + 
                                 (params.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, params.padded);
            }
        }
    }
}

private boolean confirmOverwriteIfNeeded(ExportParameters params, String[] outputFiles) {
    if (outputFiles.length <= 1) return true;
    
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            if (!params.windowless) {
                int ret = JOptionPane.showConfirmDialog(null,
                        "Some files already exist. \n" +
                                "Would you like to replace them?", "Replace?",
                                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ret != JOptionPane.OK_OPTION) {
                    return false;
                }
                // Delete the files overwrite does not correctly work
                for (String file : outputFiles) {
                    new File(file).delete();
                }
                return true;
            } else {
                IJ.error("Some files already exist; delete them and try again.");
                return false;
            }
        }
    }
    return true;
}

private void writeImage(IFormatWriter w, ExportParameters params, 
        IMetadata store, String[] outputFiles) throws FormatException, IOException {
    // Implementation would handle the actual image writing
    // This is a simplified placeholder
}

// Helper classes to reduce parameter passing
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
    boolean wasCanceled = false;
}

private static class ImageMetadata {
    int ptype = 0;
    int channels = 1;
    String title;
    String xml;
}