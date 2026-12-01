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
        String w = Macro.getValue(plugin.arg, "windowless", null);
        String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
        
        params.splitZ = z == null ? null : Boolean.valueOf(z);
        params.splitC = c == null ? null : Boolean.valueOf(c);
        params.splitT = t == null ? null : Boolean.valueOf(t);
        params.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
        params.saveRoi = sr == null ? null : Boolean.valueOf(sr);
        params.noLookupTables = Boolean.valueOf(lut);
        
        setImageFromId(id);
        plugin.arg = null;
    }
    
    // Handle legacy macro options
    if (params.outfile == null) {
        String options = Macro.getOptions();
        if (options != null) {
            String save = Macro.getValue(options, "save", null);
            if (save != null) params.outfile = save;
        }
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
            // Use current ImagePlus
        }
    }
}

private ExportParameters handleWindowlessMode(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        params.outfile = createTemporaryFile();
        if (params.outfile != null && Recorder.record) {
            Recorder.recordPath("outputfile", params.outfile);
            IJ.log("exporter outputfile " + params.outfile);
        }
    }
    return params;
}

private String createTemporaryFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        File tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        
        // Delete previous tmp file with same name if exists
        File[] list = p.listFiles();
        if (list != null) {
            for (File file : list) {
                if (file.getName().equals(n)) {
                    file.delete();
                    break;
                }
            }
        }
        
        return new File(p, n).getAbsolutePath();
    } catch (Exception e) {
        // Fall back to window mode
        return null;
    }
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile == null || params.outfile.length() == 0) {
        FileSelectionResult result = showSaveDialog();
        if (result == null) {
            Macro.abort();
            return params;
        }
        
        params.outfile = result.filePath;
        params.selectedFile = result.selectedFile;
        
        if (params.outfile == null) return params;
    } else {
        params.selectedFile = new File(params.outfile);
    }
    
    return params;
}

private FileSelectionResult showSaveDialog() {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    // Set OME-TIFF as the default output format
    setDefaultFileFilter(fc);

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
        f = handleFileExtension(fc, f, name);
        if (f != null && f.exists()) {
            int ret = JOptionPane.showConfirmDialog(fc,
                    "The file " + f.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret != JOptionPane.OK_OPTION) f = null;
        }
    }
    
    if (f == null) return null;

    // Do some ImageJ bookkeeping
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);

    if (dir == null || name == null) return null;
    
    return new FileSelectionResult(new File(dir, name).getAbsolutePath(), f);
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

private File handleFileExtension(JFileChooser fc, File f, String name) {
    FileFilter filter = fc.getFileFilter();
    if (filter instanceof ExtensionFileFilter) {
        ExtensionFileFilter eff = (ExtensionFileFilter) filter;
        String[] ext = eff.getExtensions();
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
            return new File(filePath + '.' + ext[0]);
        }
    }
    return f;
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
        SplitOptionsResult result = showSplitOptionsDialog();
        if (result == null) return params;
        
        params.splitZ = result.splitZ;
        params.splitT = result.splitT;
        params.splitC = result.splitC;
        params.padded = result.padded;
        params.noLookupTables = result.noLookupTables;
    }
    
    return params;
}

private SplitOptionsResult showSplitOptionsDialog() {
    GenericDialog multiFile = new GenericDialog("Bio-Formats Exporter - Multiple Files");
    multiFile.addCheckbox("Write_each_Z_section to a separate file", false);
    multiFile.addCheckbox("Write_each_timepoint to a separate file", false);
    multiFile.addCheckbox("Write_each_channel to a separate file", false);
    multiFile.addCheckbox("Use zero padding for filename indexes", false);
    multiFile.addCheckbox("Do_not_save_lookup_tables", false);

    // Only allow LUTs to be turned off via macro for now
    Vector checkboxes = multiFile.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
    multiFile.showDialog();

    if (multiFile.wasCanceled()) return null;

    return new SplitOptionsResult(
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean(),
        multiFile.getNextBoolean()
    );
}

private void processAndExportImage(ExportParameters params) {
    try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
        ImageProcessingContext context = prepareImageProcessingContext(w, params);
        if (context == null) return;
        
        IMetadata store = setupMetadata(context, params);
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        String[] outputFiles = prepareOutputFiles(w, store, params);
        validatePixelType(w, context.thisType);
        
        if (!confirmOverwrite(outputFiles, params.windowless)) {
            return;
        }
        
        writeImageData(w, store, outputFiles, context, params);
    } catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}

private ImageProcessingContext prepareImageProcessingContext(IFormatWriter w, ExportParameters params) {
    int ptype = getImagePixelType();
    int channels = getChannelCount();
    
    w.setWriteSequentially(true);
    FileInfo fi = imp.getOriginalFileInfo();
    String xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;
        
    return new ImageProcessingContext(ptype, channels, xml);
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
            return FormatTools.UINT8;
    }
}

private int getChannelCount() {
    return imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1;
}

private IMetadata setupMetadata(ImageProcessingContext context, ExportParameters params) {
    OMEXMLService service = null;
    IMetadata store = null;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(context.xml);
    } catch (DependencyException | ServiceException e) {
        // Handle silently
    }

    if (store == null) return null;
    
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    cleanupROI(root, store);
    processMetadataHierarchy(store, context.ptype, root);
    setupImageDimensions(store, context.channels);
    setupCalibration(store);
    setupOriginalMetadata(store);
    
    return store;
}

private void cleanupROI(OMEXMLMetadataRoot root, IMetadata store) {
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
}

private void processMetadataHierarchy(IMetadata store, int ptype, OMEXMLMetadataRoot root) {
    if (store.getImageCount() > 1) {
        // The original dataset had multiple series
        // We need to modify the IMetadata to represent the correct series
        ArrayList<Integer> matchingSeries = findMatchingSeries(store, ptype);
        
        int series = selectBestSeries(matchingSeries, store);
        if (series >= 0) {
            updateImageHierarchy(root, series);
        }
    }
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
            
            if (valid) {
                return index;
            }
        }
    } else if (matchingSeries.size() == 1) {
        return matchingSeries.get(0);
    }
    
    return 0;
}

private void updateImageHierarchy(OMEXMLMetadataRoot root, int series) {
    ome.xml.model.Image exportImage = root.getImage(series);
    List<ome.xml.model.Image> allImages = root.copyImageList();
    
    for (ome.xml.model.Image img : allImages) {
        if (!img.equals(exportImage)) {
            root.removeImage(img);
        }
    }
    store.setRoot(root);
}

private void setupImageDimensions(IMetadata store, int channels) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
    
    // Handle stack size mismatch
    if (imp.getImageStackSize() != imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void setupCalibration(IMetadata store) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void setupOriginalMetadata(IMetadata store) {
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

private String[] prepareOutputFiles(IFormatWriter w, IMetadata store, ExportParameters params) {
    String[] outputFiles = new String[]{params.outfile};
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (params.splitZ || params.splitC || params.splitT) {
        outputFiles = generateSplitFileNames(params.outfile, sizeZ, sizeC, sizeT, 
                                           params.splitZ, params.splitC, params.splitT, 
                                           params.padded, store);
    }

    adjustMetadataForNonOMEFormat(w, store, params.splitZ, params.splitC, params.splitT);
    return outputFiles;
}

private String[] generateSplitFileNames(String outfile, int sizeZ, int sizeC, int sizeT, 
                                       boolean splitZ, boolean splitC, boolean splitT, 
                                       boolean padded, IMetadata store) {
    int nFiles = calculateFileCount(sizeZ, sizeC, sizeT, splitZ, splitC, splitT);
    String[] outputFiles = new String[nFiles];

    int dot = outfile.indexOf(".", outfile.lastIndexOf(File.separator));
    String base = outfile.substring(0, dot);
    String ext = outfile.substring(dot);

    int nextFile = 0;
    for (int t = 0; t < (splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (splitZ ? "_Z%z" : "") + (splitC ? "_C%c" : "") + (splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, padded);
            }
        }
    }
    
    return outputFiles;
}

private int calculateFileCount(int sizeZ, int sizeC, int sizeT, boolean splitZ, boolean splitC, boolean splitT) {
    int nFiles = 1;
    if (splitZ) nFiles *= sizeZ;
    if (splitC) nFiles *= sizeC;
    if (splitT) nFiles *= sizeT;
    return nFiles;
}

private void adjustMetadataForNonOMEFormat(IFormatWriter w, IMetadata store, 
                                         Boolean splitZ, Boolean splitC, Boolean splitT) {
    if (!w.getFormat().startsWith("OME")) {
        if (splitZ) store.setPixelsSizeZ(new PositiveInteger(1), 0);
        if (splitC) store.setPixelsSizeC(new PositiveInteger(1), 0);
        if (splitT) store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void validatePixelType(IFormatWriter w, int thisType) {
    boolean notSupportedType = !w.isSupportedType(thisType);
    if (notSupportedType) {
        IJ.error("Pixel type (" + FormatTools.getPixelTypeString(thisType) +
                ") not supported by this format.");
    }
}

private boolean confirmOverwrite(String[] outputFiles, boolean windowless) {
    boolean filesExist = checkFilesExist(outputFiles);
    if (!filesExist) return true;
    
    if (!windowless) {
        int ret = JOptionPane.showConfirmDialog(null,
                "Some files already exist. \n" +
                        "Would you like to replace them?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) {
            return false;
        }
        // Delete the files - overwrite does not correctly work
        for (String outputFile : outputFiles) {
            new File(outputFile).delete();
        }
        return true;
    } else {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }
}

private boolean checkFilesExist(String[] outputFiles) {
    if (outputFiles.length > 1) {
        for (String outputFile : outputFiles) {
            if (new File(outputFile).exists()) {
                return true;
            }
        }
    }
    return false;
}

private void writeImageData(IFormatWriter w, IMetadata store, String[] outputFiles, 
                           ImageProcessingContext context, ExportParameters params) throws FormatException, IOException {
    setupWriterOptions(w, params.compression, params.saveRoi, store);
    
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = w.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    boolean littleEndian = determineEndianness(w);
    byte[] plane = null;
    w.setInterleaved(false);
    
    int[] no = new int[outputFiles.length];
    LUT[] luts = setupLUTs(context.channels);
    
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, size);
        ImageProcessor proc = is.getProcessor(i + 1);
        
        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }
        
        plane = processImagePlane(proc, littleEndian, context.applyCalibrationFunction, i == start);
        
        int fileIndex = getFileIndex(doStack, i, store, params.splitZ, params.splitC, params.splitT);
        saveImagePlane(w, plane, outputFiles, fileIndex, no, proc, luts, littleEndian, context.thisType, params.noLookupTables);
    }
    
    w.close();
}

private void setupWriterOptions(IFormatWriter w, String compression, Boolean saveRoi, IMetadata store) throws FormatException {
    if (compression != null) {
        w.setCompression(compression);
    }
    
    if (saveRoi != null && saveRoi) {
        ROIHandler.saveROIs(store);
    }
    
    w.setMetadataRetrieve(store);
}

private void updateProgress(boolean doStack, int currentIndex, int totalSize) {
    if (doStack) {
        BF.status(false, "Saving plane " + (currentIndex + 1) + "/" + totalSize);
        BF.progress(false, currentIndex, totalSize);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] processImagePlane(ImageProcessor proc, boolean littleEndian, 
                                boolean applyCalibrationFunction, boolean isFirstPlane) {
    int x = proc.getWidth();
    int y = proc.getHeight();
    
    if (proc instanceof ByteProcessor) {
        return processBytePlane((ByteProcessor) proc, applyCalibrationFunction);
    } else if (proc instanceof ShortProcessor) {
        return processShortPlane((ShortProcessor) proc, littleEndian, applyCalibrationFunction);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        return processColorPlane((ColorProcessor) proc, x, y, isFirstPlane);
    }
    
    return null;
}

private byte[] processBytePlane(ByteProcessor proc, boolean applyCalibrationFunction) {
    if (applyCalibrationFunction) {
        byte[] pixels = (byte[]) proc.getPixels();
        byte[] plane = new byte[pixels.length];
        float[] calibration = proc.getCalibrationTable();
        for (int pixel = 0; pixel < pixels.length; pixel++) {
            plane[pixel] = (byte) calibration[pixels[pixel] & 0xff];
        }
        return plane;
    } else {
        return (byte[]) proc.getPixels();
    }
}

private byte[] processShortPlane(ShortProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
    short[] pixels = (short[]) proc.getPixels();
    if (applyCalibrationFunction) {
        byte[] plane = new byte[pixels.length * 2];
        float[] calibration = proc.getCalibrationTable();
        for (int pixel = 0; pixel < pixels.length; pixel++) {
            short v = (short) calibration[pixels[pixel] & 0xffff];
            DataTools.unpackBytes(v, plane, pixel * 2, 2, littleEndian);
        }
        return plane;
    } else {
        return DataTools.shortsToBytes(pixels, littleEndian);
    }
}

private byte[] processColorPlane(ColorProcessor proc, int x, int y, boolean isFirstPlane) {
    byte[][] pix = new byte[3][x * y];
    proc.getRGB(pix[0], pix[1], pix[2]);
    byte[] plane = new byte[3 * x * y];
    System.arraycopy(pix[0], 0, plane, 0, x * y);
    System.arraycopy(pix[1], 0, plane, x * y, x * y);
    System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);
    return plane;
}

private int getFileIndex(boolean doStack, int planeIndex, IMetadata store, 
                        Boolean splitZ, Boolean splitC, Boolean splitT) {
    if (!doStack) return 0;
    
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    int size = imp.getStackSize();
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, size, planeIndex);
    int realZ = splitZ ? sizeZ : 1;
    int realC = splitC ? sizeC : 1;
    int realT = splitT ? sizeT : 1;
    
    if (!splitZ) coords[0] = 0;
    if (!splitC) coords[1] = 0;
    if (!splitT) coords[2] = 0;
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, 
                               coords[0], coords[1], coords[2]);
}

private void saveImagePlane(IFormatWriter w, byte[] plane, String[] outputFiles, 
                           int fileIndex, int[] no, ImageProcessor proc, LUT[] luts, 
                           boolean littleEndian, int thisType, Boolean noLookupTables) throws FormatException, IOException {
    w.changeOutputFile(outputFiles[fileIndex]);
    
    int currentChannel = getCurrentChannel();
    if (shouldSaveLookupTable(proc, noLookupTables)) {
        saveLookupTable(w, proc, luts, currentChannel, thisType, littleEndian);
    }
    
    w.saveBytes(no[fileIndex]++, plane);
}

private int getCurrentChannel() {
    // Implementation depends on context
    return 0;
}

private boolean shouldSaveLookupTable(ImageProcessor proc, Boolean noLookupTables) {
    return !proc.isDefaultLut() && (noLookupTables == null || !noLookupTables);
}

private void saveLookupTable(IFormatWriter w, ImageProcessor proc, LUT[] luts, 
                             int currentChannel, int thisType, boolean littleEndian) throws FormatException {
    if (luts[currentChannel] != null) {
        saveChannelLookupTable(w, luts[currentChannel], thisType, littleEndian);
    } else {
        w.setColorModel(proc.getColorModel());
    }
}

private void saveChannelLookupTable(IFormatWriter w, LUT lut, int thisType, boolean littleEndian) throws FormatException {
    int bpp = FormatTools.getBytesPerPixel(thisType);
    if (bpp == 1) {
        w.setColorModel(lut);
    } else if (bpp == 2) {
        save16BitLookupTable(w, lut, littleEndian);
    }
}

private void save16BitLookupTable(IFormatWriter w, LUT lut, boolean littleEndian) throws FormatException {
    int lutSize = lut.getMapSize();
    byte[][] lutBytes = new byte[3][lutSize];
    lut.getReds(lutBytes[0]);
    lut.getGreens(lutBytes[1]);
    lut.getBlues(lutBytes[2]);

    short[][] newLut = new short[3][65536];
    int bins = newLut[0].length / lutBytes[0].length;
    for (int c = 0; c < newLut.length; c++) {
        for (int q = 0; q < newLut[c].length; q++) {
            int index = q / bins;
            newLut[c][q] = (short) ((lutBytes[c][index] * lutBytes[0].length) + (q % bins));
        }
    }

    w.setColorModel(new Index16ColorModel(16, newLut[0].length, newLut, littleEndian));
}

private LUT[] setupLUTs(int channels) {
    LUT[] luts = new LUT[imp.getNChannels()];
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (imp instanceof CompositeImage) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    return luts;
}

private boolean determineEndianness(IFormatWriter w) {
    if (w.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        return !w.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (w.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        return !w.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return false;
}

// Helper classes for parameters
private static class ExportParameters {
    String outfile;
    Boolean splitZ;
    Boolean splitC;
    Boolean splitT;
    Boolean padded;
    Boolean saveRoi;
    String compression;
    Boolean noLookupTables;
    boolean windowless = false;
    File selectedFile;
}

private static class FileSelectionResult {
    String filePath;
    File selectedFile;
    
    FileSelectionResult(String filePath, File selectedFile) {
        this.filePath = filePath;
        this.selectedFile = selectedFile;
    }
}

private static class SplitOptionsResult {
    Boolean splitZ;
    Boolean splitC;
    Boolean splitT;
    Boolean padded;
    Boolean noLookupTables;
    
    SplitOptionsResult(Boolean splitZ, Boolean splitT, Boolean splitC, Boolean padded, Boolean noLookupTables) {
        this.splitZ = splitZ;
        this.splitT = splitT;
        this.splitC = splitC;
        this.padded = padded;
        this.noLookupTables = noLookupTables;
    }
}

private static class ImageProcessingContext {
    int ptype;
    int channels;
    String xml;
    int thisType;
    boolean applyCalibrationFunction;
    
    ImageProcessingContext(int ptype, int channels, String xml) {
        this.ptype = ptype;
        this.channels = channels;
        this.xml = xml;
    }
}