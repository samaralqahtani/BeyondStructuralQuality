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
        return null;
    }
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile != null && params.outfile.length() > 0) {
        params.selectedFile = new File(params.outfile);
        return params;
    }
    
    return showFileDialog(params);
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
    
    File f = fc.getSelectedFile();
    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(f);
    
    if (handleExistingFile(fc, f, name)) {
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir + name);
        params.outfile = new File(dir, name).getAbsolutePath();
        params.selectedFile = new File(params.outfile);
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

private boolean handleExistingFile(JFileChooser fc, File f, String name) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret == JOptionPane.OK_OPTION;
    } else {
        return handleFileFilterExtension(fc, f, name);
    }
}

private boolean handleFileFilterExtension(JFileChooser fc, File f, String name) {
    FileFilter filter = fc.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return true;
    }
    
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
    
    f = fc.getSelectedFile();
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
    
    return true;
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
        params.canceled = true;
    }
    
    return params;
}

private void processAndExportImage(ExportParameters params) {
    if (params.canceled) return;
    
    try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
        ImageProcessingContext context = new ImageProcessingContext();
        setupImageProcessor(context, w, params);
        processImageData(context, w, params);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private void setupImageProcessor(ImageProcessingContext context, IFormatWriter w, ExportParameters params) {
    initializePixelType(context);
    w.setWriteSequentially(true);
    
    context.store = createMetadataStore(context.ptype);
    if (context.store == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }
    
    setupMetadata(context.store, context.ptype, params);
}

private void initializePixelType(ImageProcessingContext context) {
    context.channels = 1;
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            context.ptype = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            context.channels = 3;
            context.ptype = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            context.ptype = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            context.ptype = FormatTools.FLOAT;
            break;
    }
}

private IMetadata createMetadataStore(int ptype) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        FileInfo fi = imp.getOriginalFileInfo();
        String xml = fi == null ? null : fi.description == null ? null :
                fi.description.indexOf("xml") == -1 ? null : fi.description;
        return service.createOMEXMLMetadata(xml);
    } catch (Exception e) {
        return null;
    }
}

private void setupMetadata(IMetadata store, int ptype, ExportParameters params) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    clearROIs(root, store);
    
    if (store.getImageCount() > 1) {
        adjustForMultipleSeries(store, ptype);
    }
    
    updateImageDimensions(store, params.channels);
    updateChannelInformation(store, params.channels);
    updateCalibration(store);
    handleImageStackMismatch(store);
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

private void adjustForMultipleSeries(IMetadata store, int ptype) {
    String title = imp.getTitle();
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    
    ArrayList<Integer> matchingSeries = findMatchingSeries(store, ptype, title);
    int series = selectBestSeries(matchingSeries, store);
    
    ome.xml.model.Image exportImage = root.getImage(series);
    List<ome.xml.model.Image> allImages = root.copyImageList();
    for (ome.xml.model.Image img : allImages) {
        if (!img.equals(exportImage)) {
            root.removeImage(img);
        }
    }
    store.setRoot(root);
}

private ArrayList<Integer> findMatchingSeries(IMetadata store, int ptype, String title) {
    ArrayList<Integer> matchingSeries = new ArrayList<Integer>();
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

private void updateImageDimensions(IMetadata store, int channels) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void updateChannelInformation(IMetadata store, int channels) {
    LUT[] luts = new LUT[imp.getNChannels()];
    
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (c >= store.getChannelCount(0) || store.getChannelID(0, c) == null) {
            String lsid = MetadataTools.createLSID("Channel", 0, c);
            store.setChannelID(lsid, 0, c);
        }
        store.setChannelSamplesPerPixel(new PositiveInteger(channels), 0, c);
        
        if (imp instanceof CompositeImage) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
}

private void updateCalibration(IMetadata store) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void handleImageStackMismatch(IMetadata store) {
    if (imp.getImageStackSize() !=
            imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void processImageData(ImageProcessingContext context, IFormatWriter w, ExportParameters params) throws Exception {
    prepareOutputFiles(context, w, params);
    validatePixelType(context, w);
    handleCompression(context, w, params);
    saveImageData(context, w, params);
}

private void prepareOutputFiles(ImageProcessingContext context, IFormatWriter w, ExportParameters params) {
    String[] outputFiles = new String[]{params.outfile};
    
    int sizeZ = context.store.getPixelsSizeZ(0).getValue();
    int sizeC = context.store.getPixelsSizeC(0).getValue();
    int sizeT = context.store.getPixelsSizeT(0).getValue();
    
    if (params.splitZ || params.splitC || params.splitT) {
        outputFiles = generateSplitOutputFiles(params.outfile, sizeZ, sizeC, sizeT, 
                                              params.splitZ, params.splitC, params.splitT, 
                                              params.padded, context.store);
    }
    
    adjustPixelDimensionsForSplit(context.store, params, w);
    context.outputFiles = outputFiles;
}

private String[] generateSplitOutputFiles(String outfile, int sizeZ, int sizeC, int sizeT,
                                          boolean splitZ, boolean splitC, boolean splitT,
                                          boolean padded, IMetadata store) {
    int nFiles = calculateNumberOfFiles(sizeZ, sizeC, sizeT, splitZ, splitC, splitT);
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

private int calculateNumberOfFiles(int sizeZ, int sizeC, int sizeT, boolean splitZ, boolean splitC, boolean splitT) {
    int nFiles = 1;
    if (splitZ) nFiles *= sizeZ;
    if (splitC) nFiles *= sizeC;
    if (splitT) nFiles *= sizeT;
    return nFiles;
}

private void adjustPixelDimensionsForSplit(IMetadata store, ExportParameters params, IFormatWriter w) {
    if (!w.getFormat().startsWith("OME")) {
        if (params.splitZ) store.setPixelsSizeZ(new PositiveInteger(1), 0);
        if (params.splitC) store.setPixelsSizeC(new PositiveInteger(1), 0);
        if (params.splitT) store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void validatePixelType(ImageProcessingContext context, IFormatWriter w) {
    ImageProcessor proc = imp.getImageStack().getProcessor(1);
    Image firstImage = proc.createImage();
    firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
    int thisType = AWTImageTools.getPixelType((BufferedImage) firstImage);
    
    if (proc instanceof ColorProcessor) {
        thisType = FormatTools.UINT8;
    } else if (proc instanceof ShortProcessor) {
        thisType = FormatTools.UINT16;
    }
    
    context.notSupportedType = !w.isSupportedType(thisType);
    if (context.notSupportedType) {
        IJ.error("Pixel type (" + FormatTools.getPixelTypeString(thisType) +
                ") not supported by this format.");
    }
    
    context.thisType = thisType;
}

private void handleCompression(ImageProcessingContext context, IFormatWriter w, ExportParameters params) {
    String[] codecs = w.getCompressionTypes();
    
    if (codecs != null && codecs.length > 1) {
        if (!isCompressionSelected(codecs, params.compression) && !params.windowless) {
            params.compression = showCompressionDialog(codecs, params.saveRoi);
            if (params.compression == null) return;
        }
    }
    
    if (params.compression != null) {
        w.setCompression(params.compression);
    }
}

private boolean isCompressionSelected(String[] codecs, String compression) {
    if (compression == null) return false;
    for (String codec : codecs) {
        if (codec.equals(compression)) return true;
    }
    return false;
}

private String showCompressionDialog(String[] codecs, Boolean saveRoi) {
    GenericDialog gd = new GenericDialog("Bio-Formats Exporter Options");
    gd.addChoice("Compression type: ", codecs, codecs[0]);
    
    if (saveRoi != null) {
        gd.addCheckbox("Export ROIs", saveRoi.booleanValue());
    } else {
        gd.addCheckbox("Export ROIs", true);
    }
    
    gd.showDialog();
    
    if (gd.wasCanceled()) return null;
    
    return gd.getNextChoice();
}

private void saveImageData(ImageProcessingContext context, IFormatWriter w, ExportParameters params) throws Exception {
    if (checkAndHandleExistingFiles(context.outputFiles, params.windowless)) {
        saveROIsIfNeeded(w, context.store, params.saveRoi);
        w.setMetadataRetrieve(context.store);
        writeImageSlices(context, w, params);
        w.close();
    }
}

private boolean checkAndHandleExistingFiles(String[] outputFiles, boolean windowless) {
    boolean in = false;
    for (int i = 0; i < outputFiles.length; i++) {
        if (new File(outputFiles[i]).exists()) {
            in = true;
            break;
        }
    }
    
    if (in && !windowless) {
        int ret = JOptionPane.showConfirmDialog(null,
                "Some files already exist. \n" +
                        "Would you like to replace them?", "Replace?",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) {
            return false;
        }
        for (int i = 0; i < outputFiles.length; i++) {
            new File(outputFiles[i]).delete();
        }
    } else if (in) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }
    
    return true;
}

private void saveROIsIfNeeded(IFormatWriter w, IMetadata store, Boolean saveRoi) {
    if (saveRoi != null && saveRoi.booleanValue()) {
        ROIHandler.saveROIs(store);
    }
}

private void writeImageSlices(ImageProcessingContext context, IFormatWriter w, ExportParameters params) throws Exception {
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = w.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    boolean littleEndian = getLittleEndianFlag(w);
    byte[] plane = null;
    w.setInterleaved(false);
    
    int[] no = new int[context.outputFiles.length];
    int sizeZ = context.store.getPixelsSizeZ(0).getValue();
    int sizeC = context.store.getPixelsSizeC(0).getValue();
    int sizeT = context.store.getPixelsSizeT(0).getValue();
    
    LUT[] luts = new LUT[imp.getNChannels()];
    if (imp instanceof CompositeImage) {
        for (int c = 0; c < imp.getNChannels(); c++) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, size);
        ImageProcessor proc = is.getProcessor(i + 1);
        
        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }
        
        plane = processImagePlane(proc, littleEndian, context);
        int fileIndex = getFileIndex(doStack, i, sizeZ, sizeC, sizeT, params, context);
        
        if (!context.notSupportedType) {
            w.changeOutputFile(context.outputFiles[fileIndex]);
            
            int currentChannel = FormatTools.getZCTCoords(
                    ORDER, sizeZ, sizeC, sizeT, imp.getStackSize(), i)[1];
            
            if (shouldSaveLookupTable(proc, params.noLookupTables)) {
                saveColorModel(w, proc, luts, currentChannel, context.thisType, littleEndian);
            }
            
            w.saveBytes(no[fileIndex]++, plane);
        }
    }
}

private void updateProgress(boolean doStack, int i, int size) {
    if (doStack) {
        BF.status(false, "Saving plane " + (i + 1) + "/" + size);
        BF.progress(false, i, size);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] processImagePlane(ImageProcessor proc, boolean littleEndian, ImageProcessingContext context) {
    int x = proc.getWidth();
    int y = proc.getHeight();
    
    if (proc instanceof ByteProcessor) {
        return processByteProcessor((ByteProcessor) proc, context);
    } else if (proc instanceof ShortProcessor) {
        return processShortProcessor((ShortProcessor) proc, littleEndian, context);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        return processColorProcessor((ColorProcessor) proc, x, y);
    }
    
    return null;
}

private byte[] processByteProcessor(ByteProcessor proc, ImageProcessingContext context) {
    if (context.applyCalibrationFunction) {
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

private byte[] processShortProcessor(ShortProcessor proc, boolean littleEndian, ImageProcessingContext context) {
    short[] pixels = (short[]) proc.getPixels();
    if (context.applyCalibrationFunction) {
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

private byte[] processColorProcessor(ColorProcessor proc, int x, int y) {
    byte[][] pix = new byte[3][x * y];
    proc.getRGB(pix[0], pix[1], pix[2]);
    byte[] plane = new byte[3 * x * y];
    System.arraycopy(pix[0], 0, plane, 0, x * y);
    System.arraycopy(pix[1], 0, plane, x * y, x * y);
    System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);
    return plane;
}

private int getFileIndex(boolean doStack, int currentIndex, int sizeZ, int sizeC, int sizeT, 
                         ExportParameters params, ImageProcessingContext context) {
    if (!doStack) return 0;
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, 
                                           imp.getImageStackSize(), currentIndex);
    int realZ = sizeZ;
    int realC = sizeC;
    int realT = sizeT;
    
    if (!params.splitZ) {
        coords[0] = 0;
        realZ = 1;
    }
    if (!params.splitC) {
        coords[1] = 0;
        realC = 1;
    }
    if (!params.splitT) {
        coords[2] = 0;
        realT = 1;
    }
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, 
                               coords[0], coords[1], coords[2]);
}

private boolean shouldSaveLookupTable(ImageProcessor proc, Boolean noLookupTables) {
    return !proc.isDefaultLut() && (noLookupTables == null || !noLookupTables.booleanValue());
}

private void saveColorModel(IFormatWriter w, ImageProcessor proc, LUT[] luts, 
                           int currentChannel, int thisType, boolean littleEndian) throws Exception {
    if (luts[currentChannel] != null) {
        saveLUT(w, luts[currentChannel], thisType, littleEndian);
    } else {
        w.setColorModel(proc.getColorModel());
    }
}

private void saveLUT(IFormatWriter w, LUT lut, int thisType, boolean littleEndian) throws Exception {
    int bpp = FormatTools.getBytesPerPixel(thisType);
    if (bpp == 1) {
        w.setColorModel(lut);
    } else if (bpp == 2) {
        int lutSize = lut.getMapSize();
        byte[][] lutBytes = new byte[3][lutSize];
        lut.getReds(lutBytes[0]);
        lut.getGreens(lutBytes[1]);
        lut.getBlues(lutBytes[2]);
        
        short[][] newLut = expandLUT(lutBytes, lutSize);
        w.setColorModel(new Index16ColorModel(16, newLut[0].length, newLut, littleEndian));
    }
}

private short[][] expandLUT(byte[][] lutBytes, int lutSize) {
    short[][] newLut = new short[3][65536];
    int bins = newLut[0].length / lutBytes[0].length;
    
    for (int c = 0; c < newLut.length; c++) {
        for (int q = 0; q < newLut[c].length; q++) {
            int index = q / bins;
            newLut[c][q] = (short) ((lutBytes[c][index] * lutBytes[0].length) + (q % bins));
        }
    }
    
    return newLut;
}

private boolean getLittleEndianFlag(IFormatWriter w) throws Exception {
    if (w.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        return !w.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (w.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        return !w.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return false;
}

// Helper classes to encapsulate parameters and context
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
    boolean canceled = false;
}

private static class ImageProcessingContext {
    int ptype = 0;
    int channels = 1;
    IMetadata store;
    String[] outputFiles;
    boolean notSupportedType = false;
    int thisType;
    boolean applyCalibrationFunction = false;
}