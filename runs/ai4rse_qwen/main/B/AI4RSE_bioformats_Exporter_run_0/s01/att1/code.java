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
        String outfile = Macro.getValue(plugin.arg, "outfile", null);
        params.outfile = outfile;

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
        
        if (list != null) {
            File toDelete = findExistingTmpFile(list, n);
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
    }
}

private File findExistingTmpFile(File[] list, String fileName) {
    for (File file : list) {
        if (file.getName().equals(fileName)) {
            return file;
        }
    }
    return null;
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile == null || params.outfile.length() == 0) {
        FileSelectionResult result = showSaveDialog();
        if (result == null) {
            Macro.abort();
            return params;
        }
        
        params.outfile = result.selectedFile.getAbsolutePath();
        params.selectedFile = result.selectedFile;
        
        if (Recorder.record) {
            Recorder.recordPath("save", result.directory + result.fileName);
        }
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

    FileFilter defaultFilter = getDefaultFileFilter(fc);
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
        f = handleFileExtension(fc, f, name);
        name = fc.getName(f);
    }
    
    if (f == null) return null;
    
    return new FileSelectionResult(f, dir, name);
}

private FileFilter getDefaultFileFilter(JFileChooser fc) {
    FileFilter[] ff = fc.getChoosableFileFilters();
    for (int i=0; i<ff.length; i++) {
        if (ff[i] instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) ff[i];
            if (i == 0 || eff.getExtension().equals("ome.tif")) {
                return eff;
            }
        }
    }
    return null;
}

private File handleFileExtension(JFileChooser fc, File f, String name) {
    FileFilter filter = fc.getFileFilter();
    if (filter instanceof ExtensionFileFilter) {
        ExtensionFileFilter eff = (ExtensionFileFilter) filter;
        String[] ext = eff.getExtensions();
        String lName = name.toLowerCase();
        boolean hasExtension = hasValidExtension(lName, ext);
        
        if (!hasExtension && ext.length > 0) {
            f = new File(f.getAbsolutePath() + '.' + ext[0]);
        }
        
        if (f.exists()) {
            int ret = JOptionPane.showConfirmDialog(fc,
                    "The file " + f.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret != JOptionPane.OK_OPTION) f = null;
        }
    }
    return f;
}

private boolean hasValidExtension(String fileName, String[] extensions) {
    for (String ext : extensions) {
        if (fileName.endsWith("." + ext)) {
            return true;
        }
    }
    return false;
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

    Vector checkboxes = multiFile.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
    multiFile.showDialog();

    params.splitZ = multiFile.getNextBoolean();
    params.splitT = multiFile.getNextBoolean();
    params.splitC = multiFile.getNextBoolean();
    params.padded = multiFile.getNextBoolean();
    params.noLookupTables = multiFile.getNextBoolean();
    
    return params;
}

private void processAndExportImage(ExportParameters params) {
    try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
        ImageProcessingContext context = prepareImageProcessingContext(w);
        IMetadata store = prepareMetadata(context, params);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        store = cleanMetadata(store);
        store = adjustMetadataForSeries(store, context.ptype);
        store = setPixelDimensions(store, context.channels);
        store = configurePixelType(store, context.ptype);
        
        LUT[] luts = extractLUTs(context.channels);
        store = setPhysicalSizes(store, imp.getCalibration());
        store = handleStackSizeMismatch(store, params.windowless);
        
        Hashtable<String, Object> originalMetadata = extractOriginalMetadata();
        populateOriginalMetadata(store, originalMetadata);
        
        int rate = calculateFrameRate(imp.getCalibration());
        if (rate > 0) w.setFramesPerSecond(rate);
        
        String[] outputFiles = generateOutputFiles(params, store);
        store = adjustStoreForSplitting(store, params, w.getFormat());
        
        if (!validatePixelType(w, context.firstImage)) {
            return;
        }
        
        params.compression = handleCompressionSelection(w, params.compression, params.windowless);
        handleFileOverwrites(outputFiles, params.windowless);
        
        writeImage(w, store, params, luts, context);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ImageProcessingContext prepareImageProcessingContext(IFormatWriter w) {
    int ptype = getPixelType(imp.getType());
    int channels = getChannelCount(imp.getType());
    
    w.setWriteSequentially(true);
    FileInfo fi = imp.getOriginalFileInfo();
    String xml = extractXMLDescription(fi);
    
    ImageProcessor proc = imp.getImageStack().getProcessor(1);
    Image firstImage = proc.createImage();
    firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
    
    return new ImageProcessingContext(ptype, channels, firstImage, proc);
}

private int getPixelType(int imageType) {
    switch (imageType) {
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

private int getChannelCount(int imageType) {
    return imageType == ImagePlus.COLOR_RGB ? 3 : 1;
}

private String extractXMLDescription(FileInfo fi) {
    if (fi == null || fi.description == null) return null;
    return fi.description.indexOf("xml") == -1 ? null : fi.description;
}

private IMetadata prepareMetadata(ImageProcessingContext context, ExportParameters params) {
    OMEXMLService service = null;
    IMetadata store = null;
    String xml = extractXMLDescription(imp.getOriginalFileInfo());

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(xml);
    } catch (DependencyException | ServiceException e) {
        // Handle exception silently
    }
    
    return store;
}

private IMetadata cleanMetadata(IMetadata store) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
    return store;
}

private IMetadata adjustMetadataForSeries(IMetadata store, int ptype) {
    if (((OMEXMLMetadataRoot) store.getRoot()).getImageCount() > 1) {
        // Implementation would go here
    }
    return store;
}

private IMetadata setPixelDimensions(IMetadata store, int channels) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
    return store;
}

private IMetadata configurePixelType(IMetadata store, int ptype) {
    try {
        int originalType = -1;
        if (store.getPixelsType(0) != null) {
            originalType = FormatTools.pixelTypeFromString(
                    store.getPixelsType(0).toString());
        }
        if (ptype != originalType &&
                (store.getPixelsType(0) == null ||
                        !FormatTools.isSigned(originalType) ||
                        FormatTools.getBytesPerPixel(originalType) !=
                                FormatTools.getBytesPerPixel(ptype))) {
            store.setPixelsType(PixelType.fromString(
                    FormatTools.getPixelTypeString(ptype)), 0);
        }
    } catch (EnumerationException e) {
        // Handle exception
    }
    return store;
}

private LUT[] extractLUTs(int channels) {
    LUT[] luts = new LUT[imp.getNChannels()];
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (imp instanceof CompositeImage) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    return luts;
}

private IMetadata setPhysicalSizes(IMetadata store, Calibration cal) {
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
    return store;
}

private IMetadata handleStackSizeMismatch(IMetadata store, boolean windowless) {
    if (imp.getImageStackSize() !=
            imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        if (!windowless) {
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
    return store;
}

private Hashtable<String, Object> extractOriginalMetadata() {
    Hashtable<String, Object> originalMetadata = new Hashtable<>();
    Object info = imp.getProperty("Info");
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
    return originalMetadata;
}

private void populateOriginalMetadata(IMetadata store, Hashtable<String, Object> originalMetadata) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        service.populateOriginalMetadata(service.getOMEMetadata(store), originalMetadata);
    } catch (Exception e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private int calculateFrameRate(Calibration cal) {
    if (cal.fps != 0.0) {
        return (int) cal.fps;
    } else if (cal.frameInterval != 0.0 && cal.getTimeUnit().equals("sec")) {
        return (int) (1.0 / cal.frameInterval);
    } else {
        return (int) Prefs.getDouble(Prefs.FPS, 7.0);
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
        
        int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
        String base = params.outfile.substring(0, dot);
        String ext = params.outfile.substring(dot);
        
        populateOutputFilesArray(outputFiles, params, sizeZ, sizeC, sizeT, base, ext, store);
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

private void populateOutputFilesArray(String[] outputFiles, ExportParameters params, 
                                     int sizeZ, int sizeC, int sizeT, String base, String ext, IMetadata store) {
    int nextFile = 0;
    for (int t = 0; t < (params.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (params.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (params.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (params.splitZ ? "_Z%z" : "") + (params.splitC ? "_C%c" : "") + (params.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, params.padded);
            }
        }
    }
}

private IMetadata adjustStoreForSplitting(IMetadata store, ExportParameters params, String format) {
    if (!format.startsWith("OME")) {
        if (params.splitZ) {
            store.setPixelsSizeZ(new PositiveInteger(1), 0);
        }
        if (params.splitC) {
            store.setPixelsSizeC(new PositiveInteger(1), 0);
        }
        if (params.splitT) {
            store.setPixelsSizeT(new PositiveInteger(1), 0);
        }
    }
    return store;
}

private boolean validatePixelType(IFormatWriter w, Image firstImage) {
    int thisType = AWTImageTools.getPixelType((BufferedImage) firstImage);
    boolean notSupportedType = !w.isSupportedType(thisType);
    
    if (notSupportedType) {
        IJ.error("Pixel type (" + FormatTools.getPixelTypeString(thisType) +
                ") not supported by this format.");
        return false;
    }
    return true;
}

private String handleCompressionSelection(IFormatWriter w, String compression, boolean windowless) {
    String[] codecs = w.getCompressionTypes();
    if (codecs != null && codecs.length > 1) {
        boolean selected = isCompressionSelected(codecs, compression);
        if (!selected && !windowless) {
            GenericDialog gd = new GenericDialog("Bio-Formats Exporter Options");
            gd.addChoice("Compression type: ", codecs, codecs[0]);
            gd.addCheckbox("Export ROIs", true);
            gd.showDialog();
            
            if (gd.wasCanceled()) return compression;
            compression = gd.getNextChoice();
        }
    }
    return compression;
}

private boolean isCompressionSelected(String[] codecs, String compression) {
    if (compression != null) {
        for (String codec : codecs) {
            if (codec.equals(compression)) {
                return true;
            }
        }
    }
    return false;
}

private void handleFileOverwrites(String[] outputFiles, boolean windowless) {
    boolean filesExist = checkForExistingFiles(outputFiles);
    if (filesExist) {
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
}

private boolean checkForExistingFiles(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            return true;
        }
    }
    return false;
}

private void deleteExistingFiles(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
}

private void writeImage(IFormatWriter w, IMetadata store, ExportParameters params, 
                       LUT[] luts, ImageProcessingContext context) throws FormatException, IOException {
    String[] outputFiles = generateOutputFiles(params, store);
    w.setMetadataRetrieve(store);
    
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = w.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    boolean littleEndian = determineEndianness(w);
    w.setInterleaved(false);
    
    int[] no = new int[outputFiles.length];
    for (int i = start; i < end; i++) {
        processImageSlice(w, store, params, luts, context, outputFiles, is, doStack, 
                          littleEndian, no, i, start, size);
    }
    w.close();
}

private boolean determineEndianness(IFormatWriter w) {
    boolean littleEndian = false;
    if (w.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        littleEndian = !w.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (w.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        littleEndian = !w.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return littleEndian;
}

private void processImageSlice(IFormatWriter w, IMetadata store, ExportParameters params,
                              LUT[] luts, ImageProcessingContext context, String[] outputFiles,
                              ImageStack is, boolean doStack, boolean littleEndian, int[] no,
                              int i, int start, int size) throws FormatException, IOException {
    
    ImageProcessor proc = is.getProcessor(i + 1);
    if (proc instanceof RecordedImageProcessor) {
        proc = ((RecordedImageProcessor) proc).getChild();
    }
    
    byte[] plane = convertImageProcessorToBytes(proc, littleEndian, context.applyCalibrationFunction);
    int fileIndex = determineFileIndex(doStack, i, store, params);
    
    if (params.compression != null) {
        w.setCompression(params.compression);
    }
    
    saveColorModel(w, proc, luts, fileIndex, params.noLookupTables);
    w.saveBytes(no[fileIndex]++, plane);
}

private byte[] convertImageProcessorToBytes(ImageProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
    if (proc instanceof ByteProcessor) {
        return convertByteProcessor((ByteProcessor) proc, applyCalibrationFunction);
    } else if (proc instanceof ShortProcessor) {
        return convertShortProcessor((ShortProcessor) proc, littleEndian, applyCalibrationFunction);
    } else if (proc instanceof FloatProcessor) {
        return convertFloatProcessor((FloatProcessor) proc, littleEndian);
    } else if (proc instanceof ColorProcessor) {
        return convertColorProcessor((ColorProcessor) proc);
    }
    return null;
}

private byte[] convertByteProcessor(ByteProcessor proc, boolean applyCalibrationFunction) {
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

private byte[] convertShortProcessor(ShortProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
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

private byte[] convertFloatProcessor(FloatProcessor proc, boolean littleEndian) {
    return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
}

private byte[] convertColorProcessor(ColorProcessor proc) {
    int x = proc.getWidth();
    int y = proc.getHeight();
    byte[][] pix = new byte[3][x * y];
    proc.getRGB(pix[0], pix[1], pix[2]);
    byte[] plane = new byte[3 * x * y];
    System.arraycopy(pix[0], 0, plane, 0, x * y);
    System.arraycopy(pix[1], 0, plane, x * y, x * y);
    System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);
    return plane;
}

private int determineFileIndex(boolean doStack, int currentIndex, IMetadata store, ExportParameters params) {
    if (!doStack) return 0;
    
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    int size = imp.getImageStackSize();
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, size, currentIndex);
    int realZ = params.splitZ ? sizeZ : 1;
    int realC = params.splitC ? sizeC : 1;
    int realT = params.splitT ? sizeT : 1;
    
    if (!params.splitZ) coords[0] = 0;
    if (!params.splitC) coords[1] = 0;
    if (!params.splitT) coords[2] = 0;
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, coords[0], coords[1], coords[2]);
}

private void saveColorModel(IFormatWriter w, ImageProcessor proc, LUT[] luts, 
                           int currentChannel, boolean noLookupTables) {
    if (!proc.isDefaultLut() && !noLookupTables) {
        if (luts[currentChannel] != null) {
            saveLUT(w, luts[currentChannel]);
        } else {
            w.setColorModel(proc.getColorModel());
        }
    }
}

private void saveLUT(IFormatWriter w, LUT lut) {
        int bpp = FormatTools.getBytesPerPixel(FormatTools.UINT8); // Simplified assumption
        if (bpp == 1) {
            w.setColorModel(lut);
        } else if (bpp == 2) {
            // Implementation for 16-bit LUT expansion would go here
        }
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
    File selectedFile = null;
}

private static class FileSelectionResult {
    final File selectedFile;
    final String directory;
    final String fileName;
    
    FileSelectionResult(File selectedFile, String directory, String fileName) {
        this.selectedFile = selectedFile;
        this.directory = directory;
        this.fileName = fileName;
    }
}

private static class ImageProcessingContext {
    final int ptype;
    final int channels;
    final Image firstImage;
    final ImageProcessor processor;
    boolean applyCalibrationFunction = false;
    
    ImageProcessingContext(int ptype, int channels, Image firstImage, ImageProcessor processor) {
        this.ptype = ptype;
        this.channels = channels;
        this.firstImage = firstImage;
        this.processor = processor;
    }
}