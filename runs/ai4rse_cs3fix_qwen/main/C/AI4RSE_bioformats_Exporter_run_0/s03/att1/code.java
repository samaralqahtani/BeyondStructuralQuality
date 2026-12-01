public void run() {
    ExportParameters params = parseParameters();
    if (params == null) return;

    File outputFile = getOutputFile(params);
    if (outputFile == null) return;

    params = updateParametersForWindowlessMode(params);

    if (!promptForSplitOptions(params)) return;

    try (IFormatWriter writer = new ImageWriter().getWriter(params.outfile)) {
        ExportContext context = prepareExportContext(writer, params);
        if (context == null) return;

        handleMetadata(context, params);

        String[] outputFiles = generateOutputFiles(params, context.store);

        validateAndPrepareFiles(outputFiles, params.windowless);

        performExport(writer, context, params, outputFiles);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseParameters() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params.outfile = Macro.getValue(plugin.arg, "outfile", null);
        params.parseSplitParams(plugin.arg);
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

private File getOutputFile(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        return createTemporaryFile();
    }
    
    if (params.outfile != null && params.outfile.length() > 0) {
        return new File(params.outfile);
    }
    
    return showFileDialog();
}

private File createTemporaryFile() {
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
        
        File result = new File(p, n);
        if (Recorder.record) Recorder.recordPath("outputfile", result.getAbsolutePath());
        IJ.log("exporter outputfile " + result.getAbsolutePath());
        
        tmp.delete();
        return result;
    } catch (Exception e) {
        return null;
    }
}

private File showFileDialog() {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    FileFilter defaultFilter = findDefaultFilter(fc);
    if (defaultFilter != null) fc.setFileFilter(defaultFilter);

    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }
    
    File f = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(f);
    
    if (handleExistingFile(fc, f)) {
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir + name);
        return new File(dir, name);
    } else {
        Macro.abort();
        return null;
    }
}

private FileFilter findDefaultFilter(JFileChooser fc) {
    FileFilter[] ff = fc.getChoosableFileFilters();
    for (int i = 0; i < ff.length; i++) {
        if (ff[i] instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) ff[i];
            if (i == 0 || eff.getExtension().equals("ome.tif")) {
                return eff;
            }
        }
    }
    return null;
}

private boolean handleExistingFile(JFileChooser fc, File f) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret == JOptionPane.OK_OPTION;
    }
    return true;
}

private ExportParameters updateParametersForWindowlessMode(ExportParameters params) {
    if (params.windowless) {
        if (params.splitZ == null) params.splitZ = Boolean.FALSE;
        if (params.splitC == null) params.splitC = Boolean.FALSE;
        if (params.splitT == null) params.splitT = Boolean.FALSE;
        if (params.padded == null) params.padded = Boolean.FALSE;
        if (params.noLookupTables == null) params.noLookupTables = false;
    }
    return params;
}

private boolean promptForSplitOptions(ExportParameters params) {
    if (params.splitZ == null || params.splitC == null || params.splitT == null) {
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
        
        if (multiFile.wasCanceled()) return false;
    }
    return true;
}

private ExportContext prepareExportContext(IFormatWriter writer, ExportParameters params) throws Exception {
    ExportContext context = new ExportContext();
    
    context.ptype = getImagePixelType();
    context.channels = context.ptype == FormatTools.UINT8 && imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1;
    
    writer.setWriteSequentially(true);
    FileInfo fi = imp.getOriginalFileInfo();
    context.xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;

    setupMetadataServices(context);
    if (context.store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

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
            return FormatTools.UINT8;
    }
}

private void setupMetadataServices(ExportContext context) {
    try {
        ServiceFactory factory = new ServiceFactory();
        context.service = factory.getInstance(OMEXMLService.class);
        context.store = context.service.createOMEXMLMetadata(context.xml);
    } catch (DependencyException | ServiceException e) {
        // Handle silently
    }
}

private void handleMetadata(ExportContext context, ExportParameters params) throws Exception {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) context.store.getRoot();
    clearROIs(root, context.store);
    
    if (context.xml == null) {
        context.store.createRoot();
    } else if (context.store.getImageCount() > 1) {
        handleMultipleSeries(context, params);
    }

    updateImageDimensions(context, params);
    updatePixelType(context);
    updateChannelInfo(context, params);
    updateCalibration(context);
    updateOriginalMetadata(context);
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

private void handleMultipleSeries(ExportContext context, ExportParameters params) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(context);
    int series = selectBestSeries(matchingSeries);
    
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) context.store.getRoot();
    ome.xml.model.Image exportImage = root.getImage(series);
    List<ome.xml.model.Image> allImages = root.copyImageList();
    
    for (ome.xml.model.Image img : allImages) {
        if (!img.equals(exportImage)) {
            root.removeImage(img);
        }
    }
    context.store.setRoot(root);
}

private ArrayList<Integer> findMatchingSeries(ExportContext context) {
    ArrayList<Integer> matchingSeries = new ArrayList<>();
    int ptype = context.ptype;
    
    for (int series = 0; series < context.store.getImageCount(); series++) {
        String type = context.store.getPixelsType(series).toString();
        int pixelType = FormatTools.pixelTypeFromString(type);
        if (pixelType == ptype) {
            String imageName = context.store.getImageName(series);
            if (imp.getTitle().indexOf(imageName) >= 0) {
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
            String name = context.store.getImageName(index);
            boolean valid = true;
            
            for (int j = 0; j < matchingSeries.size(); j++) {
                if (i != j) {
                    String compName = context.store.getImageName(matchingSeries.get(j));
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

private void updateImageDimensions(ExportContext context, ExportParameters params) {
    int channels = context.channels;
    context.store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    context.store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    context.store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    context.store.setPixelsSizeC(new PositiveInteger(channels * imp.getNChannels()), 0);
    context.store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);

    if (imp.getImageStackSize() != imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        handleStackSizeMismatch(context, params);
    }
}

private void handleStackSizeMismatch(ExportContext context, ExportParameters params) {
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
    context.store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
    context.store.setPixelsSizeC(new PositiveInteger(1), 0);
    context.store.setPixelsSizeT(new PositiveInteger(1), 0);
}

private void updatePixelType(ExportContext context) throws EnumerationException {
    boolean applyCalibrationFunction = false;
    try {
        int originalType = -1;
        if (context.store.getPixelsType(0) != null) {
            originalType = FormatTools.pixelTypeFromString(
                    context.store.getPixelsType(0).toString());
        }
        
        if (context.ptype != originalType &&
                (context.store.getPixelsType(0) == null ||
                        !FormatTools.isSigned(originalType) ||
                        FormatTools.getBytesPerPixel(originalType) !=
                                FormatTools.getBytesPerPixel(context.ptype))) {
            context.store.setPixelsType(PixelType.fromString(
                    FormatTools.getPixelTypeString(context.ptype)), 0);
        } else if (FormatTools.isSigned(originalType)) {
            applyCalibrationFunction = true;
        }
    } catch (EnumerationException e) {
        // Handle silently
    }
    
    if (context.store.getPixelsBinDataCount(0) == 0 ||
            context.store.getPixelsBinDataBigEndian(0, 0) == null) {
        context.store.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
    }
    
    if (context.store.getPixelsDimensionOrder(0) == null) {
        try {
            context.store.setPixelsDimensionOrder(DimensionOrder.fromString(ORDER), 0);
        } catch (EnumerationException e) {
            // Handle silently
        }
    }
}

private void updateChannelInfo(ExportContext context, ExportParameters params) {
    context.luts = new LUT[imp.getNChannels()];
    
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (c >= context.store.getChannelCount(0) || context.store.getChannelID(0, c) == null) {
            String lsid = MetadataTools.createLSID("Channel", 0, c);
            context.store.setChannelID(lsid, 0, c);
        }
        context.store.setChannelSamplesPerPixel(new PositiveInteger(context.channels), 0, c);

        if (imp instanceof CompositeImage) {
            context.luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
}

private void updateCalibration(ExportContext context) {
    Calibration cal = imp.getCalibration();
    context.store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    context.store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    context.store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    context.store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void updateOriginalMetadata(ExportContext context) {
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
        context.service.populateOriginalMetadata(context.service.getOMEMetadata(context.store), originalMetadata);
    } catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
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
        
        populateOutputFiles(outputFiles, params, sizeZ, sizeC, sizeT, base, ext, store);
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

private void populateOutputFiles(String[] outputFiles, ExportParameters params, 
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

private void validateAndPrepareFiles(String[] outputFiles, boolean windowless) {
    boolean filesExist = checkExistingFiles(outputFiles);
    
    if (filesExist && !windowless) {
        handleFileReplacement(outputFiles);
    } else if (filesExist) {
        IJ.error("Some files already exist; delete them and try again.");
    }
}

private boolean checkExistingFiles(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            return true;
        }
    }
    return false;
}

private void handleFileReplacement(String[] outputFiles) {
    int ret = JOptionPane.showConfirmDialog(null,
            "Some files already exist. \n" +
                    "Would you like to replace them?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    
    if (ret == JOptionPane.OK_OPTION) {
        for (String outputFile : outputFiles) {
            new File(outputFile).delete();
        }
    }
}

private void performExport(IFormatWriter writer, ExportContext context, 
                          ExportParameters params, String[] outputFiles) throws Exception {
    setupWriter(writer, context, params);
    
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    boolean littleEndian = getLittleEndianSetting(writer);
    int[] no = new int[outputFiles.length];
    
    for (int i = start; i < end; i++) {
        processAndSavePlane(writer, context, params, outputFiles, is, doStack, 
                           littleEndian, no, i, start, size);
    }
    
    writer.close();
}

private void setupWriter(IFormatWriter writer, ExportContext context, 
                        ExportParameters params) throws Exception {
    if (params.compression != null) {
        writer.setCompression(params.compression);
    }
    
    if (params.saveRoi != null && params.saveRoi) {
        ROIHandler.saveROIs(context.store);
    }
    
    writer.setMetadataRetrieve(context.store);
    writer.setInterleaved(false);
}

private boolean getLittleEndianSetting(IFormatWriter writer) {
    boolean littleEndian = false;
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        littleEndian = !writer.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        littleEndian = !writer.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return littleEndian;
}

private void processAndSavePlane(IFormatWriter writer, ExportContext context, 
                                ExportParameters params, String[] outputFiles, 
                                ImageStack is, boolean doStack, boolean littleEndian, 
                                int[] no, int i, int start, int size) throws Exception {
    updateStatus(doStack, i, size);
    
    ImageProcessor proc = is.getProcessor(i + 1);
    if (proc instanceof RecordedImageProcessor) {
        proc = ((RecordedImageProcessor) proc).getChild();
    }
    
    byte[] plane = convertPlaneToBytes(proc, littleEndian, context.applyCalibrationFunction);
    
    int fileIndex = getFileIndex(doStack, i, size, params, context);
    
    if (!writer.isSupportedType(getProcessorPixelType(proc))) {
        IJ.error("Pixel type not supported by this format.");
        return;
    }
    
    writer.changeOutputFile(outputFiles[fileIndex]);
    
    int currentChannel = FormatTools.getZCTCoords(
            ORDER, context.sizeZ, context.sizeC, context.sizeT, imp.getStackSize(), i)[1];
            
    if (!proc.isDefaultLut() && (params.noLookupTables == null || !params.noLookupTables)) {
        saveLookupTable(writer, context, currentChannel, proc, littleEndian);
    }
    
    writer.saveBytes(no[fileIndex]++, plane);
}

private void updateStatus(boolean doStack, int i, int size) {
    if (doStack) {
        BF.status(false, "Saving plane " + (i + 1) + "/" + size);
        BF.progress(false, i, size);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] convertPlaneToBytes(ImageProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
    if (proc instanceof ByteProcessor) {
        return handleByteProcessor((ByteProcessor) proc, applyCalibrationFunction);
    } else if (proc instanceof ShortProcessor) {
        return handleShortProcessor((ShortProcessor) proc, littleEndian, applyCalibrationFunction);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        return handleColorProcessor((ColorProcessor) proc);
    }
    return null;
}

private byte[] handleByteProcessor(ByteProcessor proc, boolean applyCalibrationFunction) {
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

private byte[] handleShortProcessor(ShortProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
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

private byte[] handleColorProcessor(ColorProcessor proc) {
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

private int getFileIndex(boolean doStack, int i, int size, ExportParameters params, ExportContext context) {
    if (doStack) {
        int[] coords = FormatTools.getZCTCoords(ORDER, context.sizeZ, context.sizeC, context.sizeT, size, i);
        int realZ = params.splitZ ? context.sizeZ : 1;
        int realC = params.splitC ? context.sizeC : 1;
        int realT = params.splitT ? context.sizeT : 1;

        if (!params.splitZ) coords[0] = 0;
        if (!params.splitC) coords[1] = 0;
        if (!params.splitT) coords[2] = 0;
        
        return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, coords[0], coords[1], coords[2]);
    }
    return 0;
}

private int getProcessorPixelType(ImageProcessor proc) {
    if (proc instanceof ColorProcessor) return FormatTools.UINT8;
    if (proc instanceof ShortProcessor) return FormatTools.UINT16;
    return AWTImageTools.getPixelType((BufferedImage) proc.createImage());
}

private void saveLookupTable(IFormatWriter writer, ExportContext context, 
                            int currentChannel, ImageProcessor proc, boolean littleEndian) throws Exception {
    if (context.luts[currentChannel] != null) {
        saveChannelLookupTable(writer, context.luts[currentChannel], littleEndian);
    } else {
        writer.setColorModel(proc.getColorModel());
    }
}

private void saveChannelLookupTable(IFormatWriter writer, LUT lut, boolean littleEndian) throws Exception {
    int bpp = FormatTools.getBytesPerPixel(getProcessorPixelType(null)); // This needs refinement
    if (bpp == 1) {
        writer.setColorModel(lut);
    } else if (bpp == 2) {
        save16BitLookupTable(writer, lut, littleEndian);
    }
}

private void save16BitLookupTable(IFormatWriter writer, LUT lut, boolean littleEndian) {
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

// Helper classes to reduce method complexity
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
    
    void parseSplitParams(String arg) {
        String z = Macro.getValue(arg, "splitZ", null);
        String c = Macro.getValue(arg, "splitC", null);
        String t = Macro.getValue(arg, "splitT", null);
        String zeroPad = Macro.getValue(arg, "padded", null);
        String sr = Macro.getValue(arg, "saveRoi", null);
        
        splitZ = z == null ? null : Boolean.valueOf(z);
        splitC = c == null ? null : Boolean.valueOf(c);
        splitT = t == null ? null : Boolean.valueOf(t);
        padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
        saveRoi = sr == null ? null : Boolean.valueOf(sr);
    }
}

private static class ExportContext {
    int ptype;
    int channels;
    String xml;
    OMEXMLService service;
    IMetadata store;
    LUT[] luts;
    boolean applyCalibrationFunction = false;
    int sizeZ, sizeC, sizeT;
}