public void run() {
    ExportParameters params = parseMacroArguments();
    params = handleFileSelection(params);
    params = handleSplitOptions(params);
    
    try (IFormatWriter writer = new ImageWriter().getWriter(params.outfile)) {
        processAndExportImage(writer, params);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseMacroArguments() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params.outfile = Macro.getValue(plugin.arg, "outfile", null);
        params.compression = Macro.getValue(plugin.arg, "compression", null);
        
        // Parse boolean parameters
        String z = Macro.getValue(plugin.arg, "splitZ", null);
        String c = Macro.getValue(plugin.arg, "splitC", null);
        String t = Macro.getValue(plugin.arg, "splitT", null);
        String zeroPad = Macro.getValue(plugin.arg, "padded", null);
        String sr = Macro.getValue(plugin.arg, "saveRoi", null);
        String w = Macro.getValue(plugin.arg, "windowless", null);
        String id = Macro.getValue(plugin.arg, "imageid", null);
        String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
        
        params.splitZ = z == null ? null : Boolean.valueOf(z);
        params.splitC = c == null ? null : Boolean.valueOf(c);
        params.splitT = t == null ? null : Boolean.valueOf(t);
        params.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
        params.saveRoi = sr == null ? null : Boolean.valueOf(sr);
        params.windowless = w == null ? Boolean.FALSE : Boolean.valueOf(w);
        params.noLookupTables = Boolean.valueOf(lut);
        
        updateImageFromId(id);
        plugin.arg = null;
    }
    
    // Handle macro options
    if (params.outfile == null) {
        String options = Macro.getOptions();
        if (options != null) {
            String save = Macro.getValue(options, "save", null);
            if (save != null) params.outfile = save;
        }
    }
    
    return params;
}

private void updateImageFromId(String id) {
    if (id != null) {
        try {
            int imageID = Integer.parseInt(id);
            ImagePlus plus = WindowManager.getImage(imageID);
            if (plus != null) imp = plus;
        } catch (Exception e) {
            // Use current ImagePlus
        }
    }
}

private ExportParameters handleFileSelection(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        params.outfile = createTemporaryFile();
    }
    
    if (params.outfile == null || params.outfile.length() == 0) {
        params.outfile = showSaveDialog();
        if (params.outfile == null) {
            Macro.abort();
            return params;
        }
    }
    
    params.outputFile = new File(params.outfile);
    return params;
}

private String createTemporaryFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        File tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        
        // Delete previous temp file with same name
        File[] list = p.listFiles();
        if (list != null) {
            for (File file : list) {
                if (file.getName().equals(n)) {
                    file.delete();
                    break;
                }
            }
        }
        
        String outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        
        tmp.delete(); // Clean up temp file
        return outfile;
    } catch (Exception e) {
        // Fall back to window mode
        return null;
    }
}

private String showSaveDialog() {
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) {
        fc.setCurrentDirectory(new File(defaultDir));
    }
    
    // Set OME-TIFF as default output format
    setDefaultFileFilter(fc);
    
    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        return null;
    }
    
    File selectedFile = fc.getSelectedFile();
    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(selectedFile);
    
    // Check if file exists and handle overwrite
    if (selectedFile.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + selectedFile.getName() + " already exists. \n" +
                "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) return null;
    }
    
    // Ensure filename matches selected filter
    name = ensureCorrectExtension(fc, selectedFile, name);
    if (name == null) return null;
    
    // Do ImageJ bookkeeping
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);
    
    return new File(dir, name).getAbsolutePath();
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

private String ensureCorrectExtension(JFileChooser fc, File selectedFile, String name) {
    FileFilter filter = fc.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) return name;
    
    ExtensionFileFilter eff = (ExtensionFileFilter) filter;
    String[] ext = eff.getExtensions();
    String lName = name.toLowerCase();
    
    boolean hasExtension = false;
    for (String s : ext) {
        if (lName.endsWith("." + s)) {
            hasExtension = true;
            break;
        }
    }
    
    if (!hasExtension && ext.length > 0) {
        name = name + "." + ext[0];
    }
    
    String filePath = selectedFile.getAbsolutePath();
    if (!filePath.endsWith("." + ext[0])) {
        File newFile = new File(filePath + '.' + ext[0]);
        if (newFile.exists()) {
            int ret = JOptionPane.showConfirmDialog(fc,
                    "The file " + newFile.getName() + " already exists. \n" +
                    "Would you like to replace it?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret != JOptionPane.OK_OPTION) return null;
        }
    }
    
    return name;
}

private ExportParameters handleSplitOptions(ExportParameters params) {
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
    
    // Hide lookup tables checkbox for GUI
    Vector checkboxes = multiFile.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
    multiFile.showDialog();
    
    params.splitZ = multiFile.getNextBoolean();
    params.splitT = multiFile.getNextBoolean();
    params.splitC = multiFile.getNextBoolean();
    params.padded = multiFile.getNextBoolean();
    params.noLookupTables = multiFile.getNextBoolean();
    
    if (multiFile.wasCanceled()) {
        Macro.abort();
    }
    
    return params;
}

private void processAndExportImage(IFormatWriter writer, ExportParameters params) 
        throws FormatException, IOException {
    ImageMetadata metadata = extractImageMetadata();
    IMetadata store = createMetadataStore(metadata);
    
    if (store == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }
    
    prepareMetadata(store, metadata);
    String[] outputFiles = generateOutputFiles(params, store);
    
    if (checkExistingFiles(outputFiles, params.windowless)) return;
    
    exportImageData(writer, store, outputFiles, params);
}

private ImageMetadata extractImageMetadata() {
    ImageMetadata metadata = new ImageMetadata();
    metadata.ptype = getPixelType(imp);
    metadata.channels = metadata.ptype == FormatTools.UINT8 && imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1;
    metadata.title = imp.getTitle();
    metadata.fi = imp.getOriginalFileInfo();
    metadata.xml = metadata.fi == null ? null : metadata.fi.description == null ? null :
            metadata.fi.description.indexOf("xml") == -1 ? null : metadata.fi.description;
    
    return metadata;
}

private int getPixelType(ImagePlus imp) {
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
            return FormatTools.UINT8;
    }
}

private IMetadata createMetadataStore(ImageMetadata metadata) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        return service.createOMEXMLMetadata(metadata.xml);
    } catch (DependencyException | ServiceException e) {
        return null;
    }
}

private void prepareMetadata(IMetadata store, ImageMetadata metadata) {
    cleanupROIs(store);
    updateImageMetadata(store, metadata);
    updateChannelMetadata(store, metadata);
    updateCalibrationMetadata(store);
    updateOriginalMetadata(store);
}

private void cleanupROIs(IMetadata store) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
}

private void updateImageMetadata(IMetadata store, ImageMetadata metadata) {
    if (metadata.xml == null) {
        store.createRoot();
    } else if (store.getImageCount() > 1) {
        adjustMultiSeriesMetadata(store, metadata);
    }
    
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(metadata.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void adjustMultiSeriesMetadata(IMetadata store, ImageMetadata metadata) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(store, metadata.ptype);
    int series = selectBestSeries(matchingSeries, store);
    
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    ome.xml.model.Image exportImage = root.getImage(series);
    List<ome.xml.model.Image> allImages = root.copyImageList();
    
    for (ome.xml.model.Image img : allImages) {
        if (!img.equals(exportImage)) {
            root.removeImage(img);
        }
    }
    store.setRoot(root);
}

private ArrayList<Integer> findMatchingSeries(IMetadata store, int ptype) {
    ArrayList<Integer> matchingSeries = new ArrayList<>();
    String title = imp.getTitle();
    
    for (int series = 0; series < store.getImageCount(); series++) {
        String type = store.getPixelsType(series).toString();
        int pixelType = FormatTools.pixelTypeFromString(type);
        if (pixelType == ptype) {
            String imageName = store.getImageName(series);
            if (title.indexOf(imageName) >= 0) {
                matchingSeries.add(series);
            }
        }
    }
    
    return matchingSeries;
}

private int selectBestSeries(ArrayList<Integer> matchingSeries, IMetadata store) {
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
            
            if (valid) return index;
        }
    } else if (matchingSeries.size() == 1) {
        return matchingSeries.get(0);
    }
    
    return 0;
}

private void updateChannelMetadata(IMetadata store, ImageMetadata metadata) {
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
}

private void updateCalibrationMetadata(IMetadata store) {
    Calibration cal = imp.getCalibration();
    
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void updateOriginalMetadata(IMetadata store) {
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
    
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        service.populateOriginalMetadata(service.getOMEMetadata(store), originalMetadata);
    } catch (ServiceException | DependencyException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private String[] generateOutputFiles(ExportParameters params, IMetadata store) {
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    if (params.splitZ || params.splitC || params.splitT) {
        return generateSplitOutputFiles(params, store, sizeZ, sizeC, sizeT);
    } else {
        return new String[]{params.outfile};
    }
}

private String[] generateSplitOutputFiles(ExportParameters params, IMetadata store, 
        int sizeZ, int sizeC, int sizeT) {
    int nFiles = calculateNumberOfFiles(params, sizeZ, sizeC, sizeT);
    String[] outputFiles = new String[nFiles];
    
    int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
    String base = params.outfile.substring(0, dot);
    String ext = params.outfile.substring(dot);
    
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
    
    return outputFiles;
}

private int calculateNumberOfFiles(ExportParameters params, int sizeZ, int sizeC, int sizeT) {
    int nFiles = 1;
    if (params.splitZ) nFiles *= sizeZ;
    if (params.splitC) nFiles *= sizeC;
    if (params.splitT) nFiles *= sizeT;
    return nFiles;
}

private boolean checkExistingFiles(String[] outputFiles, boolean windowless) {
    boolean filesExist = false;
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            filesExist = true;
            break;
        }
    }
    
    if (filesExist && !windowless) {
        int ret = JOptionPane.showConfirmDialog(null,
                "Some files already exist. \n" +
                "Would you like to replace them?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) {
            return true;
        }
        // Delete existing files
        for (String outputFile : outputFiles) {
            new File(outputFile).delete();
        }
    } else if (filesExist) {
        IJ.error("Some files already exist; delete them and try again.");
        return true;
    }
    
    return false;
}

private void exportImageData(IFormatWriter writer, IMetadata store, 
        String[] outputFiles, ExportParameters params) throws FormatException, IOException {
    // Configure writer
    configureWriter(writer, store, params);
    
    // Process and save image data
    ImageStack is = imp.getImageStack();
    boolean doStack = writer.canDoStacks() && imp.getImageStackSize() > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? imp.getImageStackSize() : start + 1;
    
    int[] fileCounters = new int[outputFiles.length];
    boolean littleEndian = determineEndianness(writer);
    
    for (int i = start; i < end; i++) {
        processAndSavePlane(writer, is, i, doStack, outputFiles, fileCounters, 
                           littleEndian, store, params);
    }
    
    writer.close();
}

private void configureWriter(IFormatWriter writer, IMetadata store, 
        ExportParameters params) throws FormatException {
    writer.setWriteSequentially(true);
    
    if (params.compression != null) {
        writer.setCompression(params.compression);
    }
    
    if (params.saveRoi != null && params.saveRoi) {
        ROIHandler.saveROIs(store);
    }
    
    writer.setMetadataRetrieve(store);
    
    // Set frames per second
    Calibration cal = imp.getCalibration();
    final int rate;
    if (cal.fps != 0.0) {
        rate = (int) cal.fps;
    } else if (cal.frameInterval != 0.0 && cal.getTimeUnit().equals("sec")) {
        rate = (int) (1.0 / cal.frameInterval);
    } else {
        rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
    }
    if (rate > 0) writer.setFramesPerSecond(rate);
}

private boolean determineEndianness(IFormatWriter writer) {
    boolean littleEndian = false;
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        littleEndian = !writer.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        littleEndian = !writer.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return littleEndian;
}

private void processAndSavePlane(IFormatWriter writer, ImageStack is, int planeIndex,
        boolean doStack, String[] outputFiles, int[] fileCounters, boolean littleEndian,
        IMetadata store, ExportParameters params) throws FormatException, IOException {
    if (doStack) {
        BF.status(false, "Saving plane " + (planeIndex + 1) + "/" + imp.getImageStackSize());
        BF.progress(false, planeIndex, imp.getImageStackSize());
    } else {
        BF.status(false, "Saving image");
    }
    
    ImageProcessor proc = is.getProcessor(planeIndex + 1);
    if (proc instanceof RecordedImageProcessor) {
        proc = ((RecordedImageProcessor) proc).getChild();
    }
    
    byte[] plane = convertPlaneToBytes(proc, littleEndian);
    int fileIndex = getFileIndexForPlane(planeIndex, doStack, params, store);
    
    writer.changeOutputFile(outputFiles[fileIndex]);
    writer.saveBytes(fileCounters[fileIndex]++, plane);
}

private byte[] convertPlaneToBytes(ImageProcessor proc, boolean littleEndian) {
    int width = proc.getWidth();
    int height = proc.getHeight();
    
    if (proc instanceof ByteProcessor) {
        return (byte[]) proc.getPixels();
    } else if (proc instanceof ShortProcessor) {
        short[] pixels = (short[]) proc.getPixels();
        return DataTools.shortsToBytes(pixels, littleEndian);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        byte[][] pix = new byte[3][width * height];
        ((ColorProcessor) proc).getRGB(pix[0], pix[1], pix[2]);
        byte[] plane = new byte[3 * width * height];
        System.arraycopy(pix[0], 0, plane, 0, width * height);
        System.arraycopy(pix[1], 0, plane, width * height, width * height);
        System.arraycopy(pix[2], 0, plane, 2 * width * height, width * height);
        return plane;
    }
    
    return null;
}

private int getFileIndexForPlane(int planeIndex, boolean doStack, 
        ExportParameters params, IMetadata store) {
    if (!doStack) return 0;
    
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    int totalSize = imp.getStackSize();
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, totalSize, planeIndex);
    int realZ = params.splitZ ? sizeZ : 1;
    int realC = params.splitC ? sizeC : 1;
    int realT = params.splitT ? sizeT : 1;
    
    if (!params.splitZ) coords[0] = 0;
    if (!params.splitC) coords[1] = 0;
    if (!params.splitT) coords[2] = 0;
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, 
                               coords[0], coords[1], coords[2]);
}

// Helper classes for cleaner parameter management
private static class ExportParameters {
    String outfile;
    Boolean splitZ;
    Boolean splitC;
    Boolean splitT;
    Boolean padded;
    Boolean saveRoi;
    String compression;
    Boolean noLookupTables;
    Boolean windowless = Boolean.FALSE;
    File outputFile;
}

private static class ImageMetadata {
    int ptype;
    int channels;
    String title;
    FileInfo fi;
    String xml;
}