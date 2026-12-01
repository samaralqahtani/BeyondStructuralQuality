public void run() {
    ExportParameters params = parseParameters();
    if (params == null) return;

    File outputFile = getOutputFile(params);
    if (outputFile == null) return;

    SplitOptions splitOptions = getSplitOptions(params);
    if (splitOptions == null) return;

    try (IFormatWriter writer = new ImageWriter().getWriter(outputFile.getAbsolutePath())) {
        exportImage(writer, outputFile, splitOptions, params);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseParameters() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params.outfile = Macro.getValue(plugin.arg, "outfile", null);
        parseMacroArguments(params);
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

private void parseMacroArguments(ExportParameters params) {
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

private File getOutputFile(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        return createTemporaryFile(params);
    }
    
    if (params.outfile != null && params.outfile.length() > 0) {
        return new File(params.outfile);
    }
    
    return showSaveDialog();
}

private File createTemporaryFile(ExportParameters params) {
    File tmp = null;
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        cleanupExistingTempFile(p, n);
        
        String outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        params.outfile = outfile;
        return new File(outfile);
    } catch (Exception e) {
        // fall back to window mode
        return null;
    } finally {
        if (tmp != null) tmp.delete();
    }
}

private void cleanupExistingTempFile(File parent, String fileName) {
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
    String dir = null, name = null;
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
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(f);
    
    if (!handleFileExists(fc, f, name)) {
        Macro.abort();
        return null;
    }
    
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);
    
    return new File(dir, name);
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

private boolean handleFileExists(JFileChooser fc, File f, String name) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret == JOptionPane.OK_OPTION;
    } else {
        return ensureFileNameMatchesFilter(fc, f, name);
    }
}

private boolean ensureFileNameMatchesFilter(JFileChooser fc, File f, String name) {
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
            f = new File(f.getAbsolutePath() + '.' + ext[0]);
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

private SplitOptions getSplitOptions(ExportParameters params) {
    if (params.windowless) {
        if (params.splitZ == null) params.splitZ = Boolean.FALSE;
        if (params.splitC == null) params.splitC = Boolean.FALSE;
        if (params.splitT == null) params.splitT = Boolean.FALSE;
        if (params.padded == null) params.padded = Boolean.FALSE;
        if (params.noLookupTables == null) params.noLookupTables = false;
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

private void exportImage(IFormatWriter writer, File outputFile, 
                         SplitOptions splitOptions, ExportParameters params) 
        throws FormatException, IOException {
    
    ImageMetadata metadata = createImageMetadata();
    if (metadata.store == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }
    
    prepareMetadata(metadata);
    String[] outputFiles = generateOutputFiles(outputFile.getAbsolutePath(), 
                                              metadata, splitOptions);
    
    if (!writer.getFormat().startsWith("OME")) {
        adjustMetadataForNonOMEFormat(metadata, splitOptions);
    }
    
    CompressionOptions compressionOptions = getCompressionOptions(writer, params, splitOptions.windowless);
    if (compressionOptions.notSupportedType) {
        IJ.error("Pixel type not supported by this format.");
        return;
    }
    
    validateAndPrepareOutputFiles(outputFiles, splitOptions.windowless);
    performExport(writer, metadata, outputFiles, compressionOptions, splitOptions);
}

private ImageMetadata createImageMetadata() {
    int ptype = getPixelType();
    int channels = getChannelCount();
    
    FileInfo fi = imp.getOriginalFileInfo();
    String xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;

    OMEXMLService service = null;
    IMetadata store = null;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(xml);
    } catch (DependencyException | ServiceException e) {
        // Handle exceptions silently
    }

    return new ImageMetadata(ptype, channels, service, store, xml);
}

private int getPixelType() {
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
    switch (imp.getType()) {
        case ImagePlus.COLOR_RGB:
            return 3;
        default:
            return 1;
    }
}

private void prepareMetadata(ImageMetadata metadata) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) metadata.store.getRoot();
    cleanupROIs(root, metadata.store);
    
    if (metadata.xml == null) {
        metadata.store.createRoot();
    } else if (metadata.store.getImageCount() > 1) {
        handleMultipleSeries(metadata);
    }
    
    updateImageDimensions(metadata);
    updateChannelInformation(metadata);
    updatePhysicalSizes(metadata);
    updateOriginalMetadata(metadata);
}

private void cleanupROIs(OMEXMLMetadataRoot root, IMetadata store) {
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    store.setRoot(root);
}

private void handleMultipleSeries(ImageMetadata metadata) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(metadata);
    int series = selectBestSeries(matchingSeries, metadata);
    
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) metadata.store.getRoot();
    ome.xml.model.Image exportImage = root.getImage(series);
    List<ome.xml.model.Image> allImages = root.copyImageList();
    
    for (ome.xml.model.Image img : allImages) {
        if (!img.equals(exportImage)) {
            root.removeImage(img);
        }
    }
    metadata.store.setRoot(root);
}

private ArrayList<Integer> findMatchingSeries(ImageMetadata metadata) {
    ArrayList<Integer> matchingSeries = new ArrayList<Integer>();
    for (int series = 0; series < metadata.store.getImageCount(); series++) {
        String type = metadata.store.getPixelsType(series).toString();
        int pixelType = FormatTools.pixelTypeFromString(type);
        if (pixelType == metadata.ptype) {
            String imageName = metadata.store.getImageName(series);
            if (imp.getTitle().indexOf(imageName) >= 0) {
                matchingSeries.add(series);
            }
        }
    }
    return matchingSeries;
}

private int selectBestSeries(ArrayList<Integer> matchingSeries, ImageMetadata metadata) {
    if (matchingSeries.size() > 1) {
        for (int i = 0; i < matchingSeries.size(); i++) {
            int index = matchingSeries.get(i);
            String name = metadata.store.getImageName(index);
            boolean valid = true;
            for (int j = 0; j < matchingSeries.size(); j++) {
                if (i != j) {
                    String compName = metadata.store.getImageName(matchingSeries.get(j));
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

private void updateImageDimensions(ImageMetadata metadata) {
    metadata.store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    metadata.store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    metadata.store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    metadata.store.setPixelsSizeC(new PositiveInteger(metadata.channels * imp.getNChannels()), 0);
    metadata.store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void updateChannelInformation(ImageMetadata metadata) {
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (c >= metadata.store.getChannelCount(0) || metadata.store.getChannelID(0, c) == null) {
            String lsid = MetadataTools.createLSID("Channel", 0, c);
            metadata.store.setChannelID(lsid, 0, c);
        }
        metadata.store.setChannelSamplesPerPixel(new PositiveInteger(metadata.channels), 0, c);
    }
}

private void updatePhysicalSizes(ImageMetadata metadata) {
    Calibration cal = imp.getCalibration();
    metadata.store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    metadata.store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    metadata.store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    metadata.store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void updateOriginalMetadata(ImageMetadata metadata) {
    Object info = imp.getProperty("Info");
    Hashtable<String, Object> originalMetadata = new Hashtable<String, Object>();
    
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
        metadata.service.populateOriginalMetadata(metadata.service.getOMEMetadata(metadata.store), originalMetadata);
    } catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private String[] generateOutputFiles(String outfile, ImageMetadata metadata, 
                                   SplitOptions splitOptions) {
    int sizeZ = metadata.store.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.store.getPixelsSizeC(0).getValue();
    int sizeT = metadata.store.getPixelsSizeT(0).getValue();
    
    if (splitOptions.splitZ || splitOptions.splitC || splitOptions.splitT) {
        return generateSplitOutputFiles(outfile, sizeZ, sizeC, sizeT, splitOptions);
    }
    
    return new String[] {outfile};
}

private String[] generateSplitOutputFiles(String outfile, int sizeZ, int sizeC, int sizeT, 
                                        SplitOptions splitOptions) {
    int nFiles = calculateNumberOfFiles(sizeZ, sizeC, sizeT, splitOptions);
    String[] outputFiles = new String[nFiles];
    
    int dot = outfile.indexOf(".", outfile.lastIndexOf(File.separator));
    String base = outfile.substring(0, dot);
    String ext = outfile.substring(dot);
    
    int nextFile = 0;
    for (int t = 0; t < (splitOptions.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (splitOptions.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (splitOptions.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (splitOptions.splitZ ? "_Z%z" : "") + 
                                (splitOptions.splitC ? "_C%c" : "") + 
                                (splitOptions.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, metadata.store, pattern, splitOptions.padded);
            }
        }
    }
    
    return outputFiles;
}

private int calculateNumberOfFiles(int sizeZ, int sizeC, int sizeT, SplitOptions splitOptions) {
    int nFiles = 1;
    if (splitOptions.splitZ) nFiles *= sizeZ;
    if (splitOptions.splitC) nFiles *= sizeC;
    if (splitOptions.splitT) nFiles *= sizeT;
    return nFiles;
}

private void adjustMetadataForNonOMEFormat(ImageMetadata metadata, SplitOptions splitOptions) {
    int sizeZ = metadata.store.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.store.getPixelsSizeC(0).getValue();
    int sizeT = metadata.store.getPixelsSizeT(0).getValue();
    
    if (splitOptions.splitZ) metadata.store.setPixelsSizeZ(new PositiveInteger(1), 0);
    if (splitOptions.splitC) metadata.store.setPixelsSizeC(new PositiveInteger(1), 0);
    if (splitOptions.splitT) metadata.store.setPixelsSizeT(new PositiveInteger(1), 0);
}

private CompressionOptions getCompressionOptions(IFormatWriter writer, 
                                               ExportParameters params, 
                                               boolean windowless) {
    String[] codecs = writer.getCompressionTypes();
    ImageProcessor proc = imp.getImageStack().getProcessor(1);
    int thisType = getImageProcessorType(proc);
    
    boolean notSupportedType = !writer.isSupportedType(thisType);
    String compression = params.compression;
    
    if (codecs != null && codecs.length > 1) {
        compression = selectCompressionType(codecs, compression, params.saveRoi, windowless);
    }
    
    return new CompressionOptions(compression, notSupportedType);
}

private int getImageProcessorType(ImageProcessor proc) {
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

private String selectCompressionType(String[] codecs, String compression, 
                                   Boolean saveRoi, boolean windowless) {
    boolean selected = false;
    if (compression != null) {
        for (String codec : codecs) {
            if (codec.equals(compression)) {
                selected = true;
                break;
            }
        }
    }
    
    if (!selected && !windowless) {
        GenericDialog gd = new GenericDialog("Bio-Formats Exporter Options");
        gd.addChoice("Compression type: ", codecs, codecs[0]);
        gd.addCheckbox("Export ROIs", saveRoi != null ? saveRoi.booleanValue() : true);
        gd.showDialog();
        
        if (!gd.wasCanceled()) {
            return gd.getNextChoice();
        }
    }
    
    return compression;
}

private void validateAndPrepareOutputFiles(String[] outputFiles, boolean windowless) {
    boolean filesExist = checkIfFilesExist(outputFiles);
    if (filesExist) {
        handleExistingFiles(outputFiles, windowless);
    }
}

private boolean checkIfFilesExist(String[] outputFiles) {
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
        if (ret == JOptionPane.OK_OPTION) {
            deleteExistingFiles(outputFiles);
        }
    } else {
        IJ.error("Some files already exist; delete them and try again.");
    }
}

private void deleteExistingFiles(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
}

private void performExport(IFormatWriter writer, ImageMetadata metadata, 
                          String[] outputFiles, CompressionOptions compressionOptions, 
                          SplitOptions splitOptions) throws FormatException, IOException {
    
    if (compressionOptions.compression != null) {
        writer.setCompression(compressionOptions.compression);
    }
    
    writer.setMetadataRetrieve(metadata.store);
    
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    boolean littleEndian = getEndianness(writer);
    byte[] plane = null;
    writer.setInterleaved(false);
    
    int[] fileIndices = new int[outputFiles.length];
    LUT[] luts = getLUTs();
    
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, size);
        proc = is.getProcessor(i + 1);
        
        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }
        
        plane = getPlaneData(proc, littleEndian, metadata.applyCalibrationFunction);
        
        int fileIndex = getFileIndex(i, doStack, splitOptions, metadata);
        
        if (!compressionOptions.notSupportedType) {
            writer.changeOutputFile(outputFiles[fileIndex]);
            
            int currentChannel = FormatTools.getZCTCoords(
                    ORDER, metadata.store.getPixelsSizeZ(0).getValue(), 
                    metadata.store.getPixelsSizeC(0).getValue() / metadata.channels,
                    metadata.store.getPixelsSizeT(0).getValue(), 
                    imp.getStackSize(), i)[1];
            
            if (!proc.isDefaultLut() && (splitOptions.noLookupTables == null || !splitOptions.noLookupTables)) {
                setColorModel(writer, luts, currentChannel, metadata.channels, littleEndian);
            }
            
            writer.saveBytes(fileIndices[fileIndex]++, plane);
        }
    }
    
    writer.close();
}

private void updateProgress(boolean doStack, int currentIndex, int totalSize) {
    if (doStack) {
        BF.status(false, "Saving plane " + (currentIndex + 1) + "/" + totalSize);
        BF.progress(false, currentIndex, totalSize);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] getPlaneData(ImageProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
    if (proc instanceof ByteProcessor) {
        return getBytePlaneData((ByteProcessor) proc, applyCalibrationFunction);
    } else if (proc instanceof ShortProcessor) {
        return getShortPlaneData((ShortProcessor) proc, littleEndian, applyCalibrationFunction);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        return getColorPlaneData((ColorProcessor) proc);
    }
    return null;
}

private byte[] getBytePlaneData(ByteProcessor proc, boolean applyCalibrationFunction) {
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

private byte[] getShortPlaneData(ShortProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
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

private byte[] getColorPlaneData(ColorProcessor proc) {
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

private int getFileIndex(int index, boolean doStack, SplitOptions splitOptions, ImageMetadata metadata) {
    if (!doStack) return 0;
    
    int sizeZ = metadata.store.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.store.getPixelsSizeC(0).getValue() / metadata.channels;
    int sizeT = metadata.store.getPixelsSizeT(0).getValue();
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, 
                                          imp.getStackSize(), index);
    int realZ = sizeZ;
    int realC = sizeC;
    int realT = sizeT;
    
    if (!splitOptions.splitZ) {
        coords[0] = 0;
        realZ = 1;
    }
    if (!splitOptions.splitC) {
        coords[1] = 0;
        realC = 1;
    }
    if (!splitOptions.splitT) {
        coords[2] = 0;
        realT = 1;
    }
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, 
                              coords[0], coords[1], coords[2]);
}

private void setColorModel(IFormatWriter writer, LUT[] luts, int currentChannel, 
                          int channels, boolean littleEndian) {
    if (luts[currentChannel] != null) {
        int bpp = FormatTools.getBytesPerPixel(getImageProcessorType(imp.getImageStack().getProcessor(1)));
        if (bpp == 1) {
            writer.setColorModel(luts[currentChannel]);
        } else if (bpp == 2) {
            set16BitColorModel(writer, luts[currentChannel], littleEndian);
        }
    } else {
        writer.setColorModel(imp.getImageStack().getProcessor(1).getColorModel());
    }
}

private void set16BitColorModel(IFormatWriter writer, LUT lut, boolean littleEndian) {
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
    
    writer.setColorModel(new Index16ColorModel(16, newLut[0].length, newLut, littleEndian));
}

private boolean getEndianness(IFormatWriter writer) {
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        return !writer.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        return !writer.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return false;
}

private LUT[] getLUTs() {
    LUT[] luts = new LUT[imp.getNChannels()];
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (imp instanceof CompositeImage) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    return luts;
}

// Helper classes to encapsulate related data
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
    final boolean windowless;
    
    SplitOptions(Boolean splitZ, Boolean splitC, Boolean splitT, 
                Boolean padded, Boolean noLookupTables) {
        this(splitZ, splitC, splitT, padded, noLookupTables, false);
    }
    
    SplitOptions(Boolean splitZ, Boolean splitC, Boolean splitT, 
                Boolean padded, Boolean noLookupTables, boolean windowless) {
        this.splitZ = splitZ;
        this.splitC = splitC;
        this.splitT = splitT;
        this.padded = padded;
        this.noLookupTables = noLookupTables;
        this.windowless = windowless;
    }
}

private static class ImageMetadata {
    final int ptype;
    final int channels;
    final OMEXMLService service;
    final IMetadata store;
    final String xml;
    boolean applyCalibrationFunction = false;
    
    ImageMetadata(int ptype, int channels, OMEXMLService service, 
                 IMetadata store, String xml) {
        this.ptype = ptype;
        this.channels = channels;
        this.service = service;
        this.store = store;
        this.xml = xml;
    }
}

private static class CompressionOptions {
    final String compression;
    final boolean notSupportedType;
    
    CompressionOptions(String compression, boolean notSupportedType) {
        this.compression = compression;
        this.notSupportedType = notSupportedType;
    }
}