public void run() {
    ExportParameters params = parseMacroArguments();
    params = handleWindowlessMode(params);
    params = getOutputFile(params);
    
    if (params.outfile == null) return;
    
    params = getSplitOptions(params);
    processAndExport(params);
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
        params.windowless = w == null ? Boolean.FALSE : Boolean.valueOf(w);
        
        updateImageFromId(id);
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
            // Use current ImagePlus
        }
    }
}

private ExportParameters handleWindowlessMode(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        params.outfile = createTempOutputFile();
    }
    return params;
}

private String createTempOutputFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        File tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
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
        
        return outfile;
    } catch (Exception e) {
        return null;
    } finally {
        // Cleanup handled by JVM
    }
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile == null || params.outfile.length() == 0) {
        FileSelectionResult result = showSaveDialog();
        if (result.canceled) {
            Macro.abort();
            return params;
        }
        params.outfile = result.filePath;
        params.selectedFile = result.selectedFile;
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

    setDefaultFileFilter(fc);
    int returnVal = fc.showSaveDialog(IJ.getInstance());
    
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        return new FileSelectionResult(true, null, null);
    }
    
    File f = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(f);
    
    if (shouldReplaceExistingFile(fc, f)) {
        f = null;
    } else {
        f = ensureCorrectExtension(fc, f, name);
        if (f != null && f.exists() && !confirmReplace(fc, f)) {
            f = null;
        }
    }
    
    if (f == null) {
        return new FileSelectionResult(true, null, null);
    }
    
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);
    
    return new FileSelectionResult(false, new File(dir, name).getAbsolutePath(), f);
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

private boolean shouldReplaceExistingFile(JFileChooser fc, File f) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret != JOptionPane.OK_OPTION;
    }
    return false;
}

private File ensureCorrectExtension(JFileChooser fc, File f, String name) {
    FileFilter filter = fc.getFileFilter();
    if (filter instanceof ExtensionFileFilter) {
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
            String filePath = f.getAbsolutePath();
            return new File(filePath + '.' + ext[0]);
        }
    }
    return f;
}

private boolean confirmReplace(JFileChooser fc, File f) {
    int ret = JOptionPane.showConfirmDialog(fc,
            "The file " + f.getName() + " already exists. \n" +
                    "Would you like to replace it?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    return ret == JOptionPane.OK_OPTION;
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
    
    if (multiFile.wasCanceled()) {
        return null;
    }
    
    return params;
}

private void processAndExport(ExportParameters params) {
    if (params == null) return;
    
    try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
        ImageMetadata metadata = extractImageMetadata();
        OMEXMLService service = createOMEXMLService();
        IMetadata store = createMetadataStore(service, metadata.xml);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        prepareMetadata(store, service, metadata, params);
        String[] outputFiles = generateOutputFiles(params, store);
        
        if (!validateFileOverwrites(outputFiles, params.windowless)) {
            return;
        }
        
        performExport(w, store, outputFiles, params);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ImageMetadata extractImageMetadata() {
    int ptype = getPixelType(imp.getType());
    int channels = imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1;
    FileInfo fi = imp.getOriginalFileInfo();
    String xml = fi == null ? null : fi.description == null ? null :
            fi.description.indexOf("xml") == -1 ? null : fi.description;
            
    return new ImageMetadata(ptype, channels, xml);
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
            return 0;
    }
}

private OMEXMLService createOMEXMLService() {
    try {
        ServiceFactory factory = new ServiceFactory();
        return factory.getInstance(OMEXMLService.class);
    } catch (DependencyException | ServiceException e) {
        return null;
    }
}

private IMetadata createMetadataStore(OMEXMLService service, String xml) {
    if (service == null) return null;
    
    try {
        return service.createOMEXMLMetadata(xml);
    } catch (ServiceException e) {
        return null;
    }
}

private void prepareMetadata(IMetadata store, OMEXMLService service, 
                             ImageMetadata metadata, ExportParameters params) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    cleanupROIs(root, store);
    updateImageMetadata(store, service, metadata, params);
    updateCalibrationMetadata(store, metadata);
}

private void cleanupROIs(OMEXMLMetadataRoot root, IMetadata store) {
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    store.setRoot(root);
}

private void updateImageMetadata(IMetadata store, OMEXMLService service, 
                                 ImageMetadata metadata, ExportParameters params) {
    if (store.getImageCount() > 1) {
        adjustForMultipleSeries(store, metadata.ptype, imp.getTitle());
    }
    
    updatePixelDimensions(store, metadata.channels);
    updatePixelType(store, metadata.ptype);
    updateChannels(store, imp, params.noLookupTables);
    updatePhysicalSizes(store, imp.getCalibration());
}

private void adjustForMultipleSeries(IMetadata store, int ptype, String title) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(store, ptype, title);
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

private ArrayList<Integer> findMatchingSeries(IMetadata store, int ptype, String title) {
    ArrayList<Integer> matchingSeries = new ArrayList<>();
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

private void updatePixelDimensions(IMetadata store, int channels) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void updatePixelType(IMetadata store, int ptype) {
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
        // Ignore
    }
}

private void updateChannels(IMetadata store, ImagePlus imp, Boolean noLookupTables) {
    LUT[] luts = new LUT[imp.getNChannels()];
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (c >= store.getChannelCount(0) || store.getChannelID(0, c) == null) {
            String lsid = MetadataTools.createLSID("Channel", 0, c);
            store.setChannelID(lsid, 0, c);
        }
        store.setChannelSamplesPerPixel(new PositiveInteger(
                imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1), 0, c);

        if (imp instanceof CompositeImage) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
}

private void updatePhysicalSizes(IMetadata store, Calibration cal) {
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private String[] generateOutputFiles(ExportParameters params, IMetadata store) {
    String outfile = params.outfile;
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    if (!(params.splitZ || params.splitC || params.splitT)) {
        return new String[]{outfile};
    }
    
    int nFiles = calculateFileCount(params, sizeZ, sizeC, sizeT);
    String[] outputFiles = new String[nFiles];
    
    int dot = outfile.indexOf(".", outfile.lastIndexOf(File.separator));
    String base = outfile.substring(0, dot);
    String ext = outfile.substring(dot);
    
    populateOutputFiles(outputFiles, base, ext, params, sizeZ, sizeC, sizeT, store);
    return outputFiles;
}

private int calculateFileCount(ExportParameters params, int sizeZ, int sizeC, int sizeT) {
    int nFiles = 1;
    if (params.splitZ) nFiles *= sizeZ;
    if (params.splitC) nFiles *= sizeC;
    if (params.splitT) nFiles *= sizeT;
    return nFiles;
}

private void populateOutputFiles(String[] outputFiles, String base, String ext, 
                                ExportParameters params, int sizeZ, int sizeC, int sizeT, 
                                IMetadata store) {
    int nextFile = 0;
    for (int t = 0; t < (params.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (params.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (params.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, 
                        sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (params.splitZ ? "_Z%z" : "") + 
                        (params.splitC ? "_C%c" : "") + (params.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, params.padded);
            }
        }
    }
}

private boolean validateFileOverwrites(String[] outputFiles, Boolean windowless) {
    boolean filesExist = checkFilesExist(outputFiles);
    if (!filesExist) return true;
    
    if (windowless) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }
    
    return confirmFileReplacement(outputFiles);
}

private boolean checkFilesExist(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            return true;
        }
    }
    return false;
}

private boolean confirmFileReplacement(String[] outputFiles) {
    int ret = JOptionPane.showConfirmDialog(null,
            "Some files already exist. \n" +
                    "Would you like to replace them?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    
    if (ret != JOptionPane.OK_OPTION) {
        return false;
    }
    
    // Delete existing files
    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
    return true;
}

private void performExport(IFormatWriter w, IMetadata store, String[] outputFiles, 
                          ExportParameters params) throws FormatException, IOException {
    setupWriter(w, store, params.compression, params.saveRoi);
    w.setMetadataRetrieve(store);
    
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = w.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    boolean littleEndian = getLittleEndianSetting(w);
    int[] fileCounters = new int[outputFiles.length];
    
    exportImageSlices(w, store, is, doStack, start, end, littleEndian, 
                     fileCounters, outputFiles, params, size);
    w.close();
}

private void setupWriter(IFormatWriter w, IMetadata store, String compression, Boolean saveRoi) 
        throws FormatException {
    if (compression != null) {
        w.setCompression(compression);
    }
    if (saveRoi != null && saveRoi) {
        ROIHandler.saveROIs(store);
    }
    w.setMetadataRetrieve(store);
}

private boolean getLittleEndianSetting(IFormatWriter w) {
    if (w.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        return !w.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (w.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        return !w.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return false;
}

private void exportImageSlices(IFormatWriter w, IMetadata store, ImageStack is, 
                              boolean doStack, int start, int end, boolean littleEndian,
                              int[] fileCounters, String[] outputFiles, ExportParameters params,
                              int totalSize) throws FormatException, IOException {
    LUT[] luts = extractLUTs(imp);
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    int thisType = getImagePixelType(is);
    
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, totalSize);
        ImageProcessor proc = is.getProcessor(i + 1);
        
        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }
        
        byte[] plane = convertPlaneToBytes(proc, littleEndian, thisType);
        int fileIndex = getFileIndex(doStack, i, sizeZ, sizeC, sizeT, params, store);
        
        if (plane != null) {
            w.changeOutputFile(outputFiles[fileIndex]);
            saveColorModel(w, proc, luts, i, start, sizeC, thisType, littleEndian, params.noLookupTables);
            w.saveBytes(fileCounters[fileIndex]++, plane);
        }
    }
}

private LUT[] extractLUTs(ImagePlus imp) {
    LUT[] luts = new LUT[imp.getNChannels()];
    if (imp instanceof CompositeImage) {
        for (int c = 0; c < imp.getNChannels(); c++) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    return luts;
}

private int getImagePixelType(ImageStack is) {
    ImageProcessor proc = is.getProcessor(1);
    Image firstImage = proc.createImage();
    firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
    int thisType = AWTImageTools.getPixelType((BufferedImage) firstImage);
    
    if (proc instanceof ColorProcessor) {
        thisType = FormatTools.UINT8;
    } else if (proc instanceof ShortProcessor) {
        thisType = FormatTools.UINT16;
    }
    return thisType;
}

private void updateProgress(boolean doStack, int currentIndex, int totalSize) {
    if (doStack) {
        BF.status(false, "Saving plane " + (currentIndex + 1) + "/" + totalSize);
        BF.progress(false, currentIndex, totalSize);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] convertPlaneToBytes(ImageProcessor proc, boolean littleEndian, int thisType) {
    if (proc instanceof ByteProcessor) {
        return (byte[]) proc.getPixels();
    } else if (proc instanceof ShortProcessor) {
        return DataTools.shortsToBytes((short[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        return convertColorProcessorToBytes((ColorProcessor) proc);
    }
    return null;
}

private byte[] convertColorProcessorToBytes(ColorProcessor proc) {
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

private int getFileIndex(boolean doStack, int planeIndex, int sizeZ, int sizeC, int sizeT, 
                         ExportParameters params, IMetadata store) {
    if (!doStack) return 0;
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, 
            sizeZ * sizeC * sizeT, planeIndex);
    int realZ = params.splitZ ? sizeZ : 1;
    int realC = params.splitC ? sizeC : 1;
    int realT = params.splitT ? sizeT : 1;
    
    if (!params.splitZ) coords[0] = 0;
    if (!params.splitC) coords[1] = 0;
    if (!params.splitT) coords[2] = 0;
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT,
            realZ * realC * realT, coords[0], coords[1], coords[2]);
}

private void saveColorModel(IFormatWriter w, ImageProcessor proc, LUT[] luts, 
                           int planeIndex, int startIndex, int sizeC, int thisType, 
                           boolean littleEndian, Boolean noLookupTables) 
        throws FormatException {
    if (proc.isDefaultLut() || (noLookupTables != null && noLookupTables)) {
        return;
    }
    
    int currentChannel = FormatTools.getZCTCoords(ORDER, 
            imp.getNSlices(), imp.getNChannels(), imp.getNFrames(), 
            imp.getStackSize(), planeIndex)[1];
            
    if (currentChannel < luts.length && luts[currentChannel] != null) {
        saveLUTColorModel(w, luts[currentChannel], thisType, littleEndian);
    } else {
        w.setColorModel(proc.getColorModel());
    }
}

private void saveLUTColorModel(IFormatWriter w, LUT lut, int thisType, boolean littleEndian) 
        throws FormatException {
    int bpp = FormatTools.getBytesPerPixel(thisType);
    if (bpp == 1) {
        w.setColorModel(lut);
    } else if (bpp == 2) {
        int lutSize = lut.getMapSize();
        byte[][] lutBytes = new byte[3][lutSize];
        lut.getReds(lutBytes[0]);
        lut.getGreens(lutBytes[1]);
        lut.getBlues(lutBytes[2]);
        
        short[][] newLut = expandLUTTo16Bit(lutBytes);
        w.setColorModel(new Index16ColorModel(16, newLut[0].length, newLut, littleEndian));
    }
}

private short[][] expandLUTTo16Bit(byte[][] lutBytes) {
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

// Helper classes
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
    File selectedFile;
}

private static class FileSelectionResult {
    boolean canceled;
    String filePath;
    File selectedFile;
    
    FileSelectionResult(boolean canceled, String filePath, File selectedFile) {
        this.canceled = canceled;
        this.filePath = filePath;
        this.selectedFile = selectedFile;
    }
}

private static class ImageMetadata {
    int ptype;
    int channels;
    String xml;
    
    ImageMetadata(int ptype, int channels, String xml) {
        this.ptype = ptype;
        this.channels = channels;
        this.xml = xml;
    }
}