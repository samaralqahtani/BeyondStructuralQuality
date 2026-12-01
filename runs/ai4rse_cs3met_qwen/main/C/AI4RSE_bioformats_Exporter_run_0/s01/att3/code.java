public void run() {
    ExportContext context = new ExportContext();
    
    if (!initializeContext(context)) return;
    if (!setupOutputFile(context)) return;
    if (!configureSplitOptions(context)) return;
    if (!executeExport(context)) return;
}

private boolean initializeContext(ExportContext context) {
    if (plugin.arg != null) {
        parseMacroArguments(context);
        plugin.arg = null;
    }
    
    if (context.outputFile == null) {
        String options = Macro.getOptions();
        if (options != null) {
            String save = Macro.getValue(options, "save", null);
            if (save != null) context.outputFile = save;
        }
    }
    
    return true;
}

private void parseMacroArguments(ExportContext context) {
    context.outputFile = Macro.getValue(plugin.arg, "outfile", null);
    context.compression = Macro.getValue(plugin.arg, "compression", null);
    
    String z = Macro.getValue(plugin.arg, "splitZ", null);
    String c = Macro.getValue(plugin.arg, "splitC", null);
    String t = Macro.getValue(plugin.arg, "splitT", null);
    String zeroPad = Macro.getValue(plugin.arg, "padded", null);
    String sr = Macro.getValue(plugin.arg, "saveRoi", null);
    String id = Macro.getValue(plugin.arg, "imageid", null);
    String w = Macro.getValue(plugin.arg, "windowless", null);
    String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
    
    context.splitZ = z == null ? null : Boolean.valueOf(z);
    context.splitC = c == null ? null : Boolean.valueOf(c);
    context.splitT = t == null ? null : Boolean.valueOf(t);
    context.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
    context.saveRoi = sr == null ? null : Boolean.valueOf(sr);
    context.noLookupTables = Boolean.valueOf(lut);
    context.windowless = w == null ? Boolean.FALSE : Boolean.valueOf(w);
    
    updateImageFromId(id);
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

private boolean setupOutputFile(ExportContext context) {
    if (context.windowless && (context.outputFile == null || context.outputFile.isEmpty())) {
        context.outputFile = createTempOutputFile(context);
        if (context.outputFile == null) {
            return false;
        }
    }
    
    if (context.outputFile == null || context.outputFile.isEmpty()) {
        return showFileDialog(context);
    }
    
    context.selectedFile = new File(context.outputFile);
    return true;
}

private String createTempOutputFile(ExportContext context) {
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
        // Clean up temp file
    }
}

private boolean showFileDialog(ExportContext context) {
    FileDialogResult result = showDialogAndGetFile();
    if (result.cancelled) {
        Macro.abort();
        return false;
    }
    
    context.outputFile = result.filePath;
    context.selectedFile = result.selectedFile;
    
    // Do ImageJ bookkeeping
    OpenDialog.setDefaultDirectory(result.directory);
    if (Recorder.record) Recorder.recordPath("save", result.directory + result.fileName);
    
    return true;
}

private FileDialogResult showDialogAndGetFile() {
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    setDefaultFileFilter(fc);
    int returnVal = fc.showSaveDialog(IJ.getInstance());
    
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        return new FileDialogResult(true, null, null, null, null);
    }
    
    File selectedFile = fc.getSelectedFile();
    String directory = fc.getCurrentDirectory().getPath() + File.separator;
    String fileName = fc.getName(selectedFile);
    
    if (selectedFile.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + selectedFile.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) {
            return new FileDialogResult(true, null, null, null, null);
        }
    } else {
        // Ensure filename matches selected filter
        FileFilter filter = fc.getFileFilter();
        if (filter instanceof ExtensionFileFilter) {
            selectedFile = ensureCorrectExtension(selectedFile, fileName, (ExtensionFileFilter) filter);
            if (selectedFile != null && selectedFile.exists()) {
                int ret = JOptionPane.showConfirmDialog(fc,
                        "The file " + selectedFile.getName() + " already exists. \n" +
                                "Would you like to replace it?", "Replace?",
                                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ret != JOptionPane.OK_OPTION) {
                    return new FileDialogResult(true, null, null, null, null);
                }
            }
        }
    }
    
    String filePath = new File(directory, fileName).getAbsolutePath();
    return new FileDialogResult(false, filePath, selectedFile, directory, fileName);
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

private File ensureCorrectExtension(File f, String name, ExtensionFileFilter filter) {
    String[] ext = filter.getExtensions();
    String lName = name.toLowerCase();
    boolean hasExtension = false;
    for (int i = 0; i < ext.length; i++) {
        if (lName.endsWith("." + ext[i])) {
            hasExtension = true;
            break;
        }
    }
    if (!hasExtension && ext.length > 0) {
        // Append chosen extension
        name = name + "." + ext[0];
    }

    String filePath = f.getAbsolutePath();
    if (!filePath.endsWith("." + ext[0])) {
        return new File(filePath + '.' + ext[0]);
    }
    return f;
}

private boolean configureSplitOptions(ExportContext context) {
    if (context.windowless) {
        if (context.splitZ == null) context.splitZ = Boolean.FALSE;
        if (context.splitC == null) context.splitC = Boolean.FALSE;
        if (context.splitT == null) context.splitT = Boolean.FALSE;
        if (context.padded == null) context.padded = Boolean.FALSE;
        if (context.noLookupTables == null) context.noLookupTables = false;
    }
    
    if (context.splitZ == null || context.splitC == null || context.splitT == null) {
        return showSplitOptionsDialog(context);
    }
    
    return true;
}

private boolean showSplitOptionsDialog(ExportContext context) {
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

    context.splitZ = multiFile.getNextBoolean();
    context.splitT = multiFile.getNextBoolean();
    context.splitC = multiFile.getNextBoolean();
    context.padded = multiFile.getNextBoolean();
    context.noLookupTables = multiFile.getNextBoolean();
    
    return !multiFile.wasCanceled();
}

private boolean executeExport(ExportContext context) {
    try (IFormatWriter writer = new ImageWriter().getWriter(context.outputFile)) {
        ExportData data = prepareExportData();
        MetadataContext metadataContext = prepareMetadata(data);
        
        if (metadataContext.store == null) {
            IJ.error("OME-XML Java library not found.");
            return false;
        }
        
        String[] outputFiles = generateOutputFiles(context, metadataContext.store);
        
        if (!validateAndHandleExistingFiles(outputFiles, context.windowless)) {
            return false;
        }
        
        return performWriting(writer, metadataContext, outputFiles, context, data);
    } catch (FormatException | IOException e) {
        WindowTools.reportException(e);
        return false;
    }
}

private ExportData prepareExportData() {
    int pixelType = getPixelType(imp.getType());
    int channels = imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1;
    FileInfo fileInfo = imp.getOriginalFileInfo();
    String xmlDescription = fileInfo == null ? null : fileInfo.description;
    String xml = (xmlDescription == null || xmlDescription.indexOf("xml") == -1) ? null : xmlDescription;
    
    return new ExportData(pixelType, channels, xml);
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

private MetadataContext prepareMetadata(ExportData data) {
    OMEXMLService service = null;
    IMetadata store = null;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(data.xml);
    } catch (DependencyException | ServiceException e) {
        // Handle silently
    }

    if (store == null) {
        return new MetadataContext(null, null);
    }

    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    cleanupROIs(root, store);
    
    if (data.xml == null) {
        store.createRoot();
    } else if (store.getImageCount() > 1) {
        adjustForMultipleSeries(store, data.pixelType, imp.getTitle());
    }

    updatePixelDimensions(store, data.channels);
    updatePixelTypeInfo(store, data.pixelType);
    updateChannels(store);
    updateCalibration(store, imp.getCalibration());
    updateOriginalMetadata(store);

    return new MetadataContext(service, store);
}

private void cleanupROIs(OMEXMLMetadataRoot root, IMetadata store) {
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    store.setRoot(root);
}

private void adjustForMultipleSeries(IMetadata store, int pixelType, String title) {
    ArrayList<Integer> matchingSeries = new ArrayList<>();
    for (int series = 0; series < store.getImageCount(); series++) {
        String type = store.getPixelsType(series).toString();
        int seriesPixelType = FormatTools.pixelTypeFromString(type);
        if (seriesPixelType == pixelType) {
            String imageName = store.getImageName(series);
            if (title.indexOf(imageName) >= 0) {
                matchingSeries.add(series);
            }
        }
    }

    int series = 0;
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
                series = index;
                break;
            }
        }
    } else if (matchingSeries.size() == 1) {
        series = matchingSeries.get(0);
    }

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

private void updatePixelDimensions(IMetadata store, int channels) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);

    if (imp.getImageStackSize() != imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void updatePixelTypeInfo(IMetadata store, int pixelType) {
    try {
        int originalType = -1;
        if (store.getPixelsType(0) != null) {
            originalType = FormatTools.pixelTypeFromString(store.getPixelsType(0).toString());
        }
        
        if (pixelType != originalType &&
                (store.getPixelsType(0) == null ||
                        !FormatTools.isSigned(originalType) ||
                        FormatTools.getBytesPerPixel(originalType) != FormatTools.getBytesPerPixel(pixelType))) {
            store.setPixelsType(PixelType.fromString(FormatTools.getPixelTypeString(pixelType)), 0);
        }
    } catch (EnumerationException e) {
        // Ignore
    }

    if (store.getPixelsBinDataCount(0) == 0 || store.getPixelsBinDataBigEndian(0, 0) == null) {
        store.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
    }
    
    if (store.getPixelsDimensionOrder(0) == null) {
        try {
            store.setPixelsDimensionOrder(DimensionOrder.fromString(ORDER), 0);
        } catch (EnumerationException e) {
            // Ignore
        }
    }
}

private void updateChannels(IMetadata store) {
    for (int c = 0; c < imp.getNChannels(); c++) {
        if (c >= store.getChannelCount(0) || store.getChannelID(0, c) == null) {
            String lsid = MetadataTools.createLSID("Channel", 0, c);
            store.setChannelID(lsid, 0, c);
        }
        store.setChannelSamplesPerPixel(new PositiveInteger(
                imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1), 0, c);
    }
}

private void updateCalibration(IMetadata store, Calibration cal) {
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    
    final int rate;
    if (cal.fps != 0.0) {
        rate = (int) cal.fps;
    } else if (cal.frameInterval != 0.0 && cal.getTimeUnit().equals("sec")) {
        rate = (int) (1.0 / cal.frameInterval);
    } else {
        rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
    }
    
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
    
    // TODO: Populate original metadata through service
}

private String[] generateOutputFiles(ExportContext context, IMetadata store) {
    String outfile = context.outputFile;
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (!(context.splitZ || context.splitC || context.splitT)) {
        return new String[]{outfile};
    }

    int nFiles = 1;
    if (context.splitZ) nFiles *= sizeZ;
    if (context.splitC) nFiles *= sizeC;
    if (context.splitT) nFiles *= sizeT;

    String[] outputFiles = new String[nFiles];
    int dot = outfile.indexOf(".", outfile.lastIndexOf(File.separator));
    String base = outfile.substring(0, dot);
    String ext = outfile.substring(dot);

    int nextFile = 0;
    for (int t = 0; t < (context.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (context.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (context.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (context.splitZ ? "_Z%z" : "") + 
                               (context.splitC ? "_C%c" : "") + 
                               (context.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, context.padded);
            }
        }
    }

    return outputFiles;
}

private boolean validateAndHandleExistingFiles(String[] outputFiles, boolean windowless) {
    boolean anyExists = false;
    for (String file : outputFiles) {
        if (new File(file).exists()) {
            anyExists = true;
            break;
        }
    }
    
    if (!anyExists) return true;
    
    if (windowless) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }
    
    int ret = JOptionPane.showConfirmDialog(null,
            "Some files already exist. \n" +
                    "Would you like to replace them?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    if (ret != JOptionPane.OK_OPTION) {
        return false;
    }
    
    // Delete the files - overwrite does not correctly work
    for (String file : outputFiles) {
        new File(file).delete();
    }
    
    return true;
}

private boolean performWriting(IFormatWriter writer, MetadataContext metadataContext, 
                              String[] outputFiles, ExportContext context, ExportData data) 
        throws FormatException, IOException {
    
    String[] codecs = writer.getCompressionTypes();
    if (codecs != null && codecs.length > 1) {
        boolean selected = false;
        if (context.compression != null) {
            for (String codec : codecs) {
                if (codec.equals(context.compression)) {
                    selected = true;
                    break;
                }
            }
        }
        if (!selected && !context.windowless) {
            GenericDialog gd = new GenericDialog("Bio-Formats Exporter Options");
            gd.addChoice("Compression type: ", codecs, codecs[0]);
            if (context.saveRoi != null) {
                gd.addCheckbox("Export ROIs", context.saveRoi);
            } else {
                gd.addCheckbox("Export ROIs", true);
            }
            gd.showDialog();
            context.saveRoi = gd.getNextBoolean();

            if (gd.wasCanceled()) return false;
            context.compression = gd.getNextChoice();
        }
    }
    
    if (context.selectedFile != null) context.selectedFile.delete();

    if (context.compression != null) {
        writer.setCompression(context.compression);
    }
    
    if (context.saveRoi != null && context.saveRoi) {
        ROIHandler.saveROIs(metadataContext.store);
    }
    
    writer.setMetadataRetrieve(metadataContext.store);

    int size = imp.getImageStackSize();
    ImageStack imageStack = imp.getImageStack();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;

    boolean littleEndian = determineLittleEndian(writer);
    byte[] plane = null;
    writer.setInterleaved(false);

    int[] fileCounters = new int[outputFiles.length];
    LUT[] luts = extractLUTs();
    
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, size);
        ImageProcessor proc = imageStack.getProcessor(i + 1);

        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }

        plane = convertPlaneToBytes(proc, littleEndian, data.pixelType, plane);
        int fileIndex = getFileIndex(doStack, i, metadataContext.store, context);

        writer.changeOutputFile(outputFiles[fileIndex]);
        saveColorModel(writer, proc, luts, i, data.pixelType, littleEndian, context.noLookupTables);
        writer.saveBytes(fileCounters[fileIndex]++, plane);
    }
    
    writer.close();
    return true;
}

private LUT[] extractLUTs() {
    LUT[] luts = new LUT[imp.getNChannels()];
    if (imp instanceof CompositeImage) {
        for (int c = 0; c < imp.getNChannels(); c++) {
            luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
        }
    }
    return luts;
}

private void updateProgress(boolean doStack, int currentIndex, int totalSize) {
    if (doStack) {
        BF.status(false, "Saving plane " + (currentIndex + 1) + "/" + totalSize);
        BF.progress(false, currentIndex, totalSize);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] convertPlaneToBytes(ImageProcessor proc, boolean littleEndian, int pixelType, byte[] reuseArray) {
    if (proc instanceof ByteProcessor) {
        return (byte[]) proc.getPixels();
    } else if (proc instanceof ShortProcessor) {
        return DataTools.shortsToBytes((short[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        int x = proc.getWidth();
        int y = proc.getHeight();
        byte[][] pix = new byte[3][x * y];
        ((ColorProcessor) proc).getRGB(pix[0], pix[1], pix[2]);
        byte[] plane = reuseArray != null && reuseArray.length == 3 * x * y ? reuseArray : new byte[3 * x * y];
        System.arraycopy(pix[0], 0, plane, 0, x * y);
        System.arraycopy(pix[1], 0, plane, x * y, x * y);
        System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);
        return plane;
    }
    return null;
}

private int getFileIndex(boolean doStack, int planeIndex, IMetadata store, ExportContext context) {
    if (!doStack) return 0;
    
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, planeIndex);
    
    int realZ = context.splitZ ? sizeZ : 1;
    int realC = context.splitC ? sizeC : 1;
    int realT = context.splitT ? sizeT : 1;

    if (!context.splitZ) coords[0] = 0;
    if (!context.splitC) coords[1] = 0;
    if (!context.splitT) coords[2] = 0;
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, coords[0], coords[1], coords[2]);
}

private boolean determineLittleEndian(IFormatWriter writer) {
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        return !writer.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        return !writer.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return false;
}

private void saveColorModel(IFormatWriter writer, ImageProcessor proc, LUT[] luts, 
                           int planeIndex, int pixelType, boolean littleEndian, Boolean noLookupTables) 
        throws FormatException {
    if (proc.isDefaultLut() || (noLookupTables != null && noLookupTables)) {
        return;
    }
    
    int currentChannel = FormatTools.getZCTCoords(ORDER, 
            imp.getNSlices(), imp.getNChannels(), imp.getNFrames(), 
            imp.getStackSize(), planeIndex)[1];
            
    if (currentChannel < luts.length && luts[currentChannel] != null) {
        int bpp = FormatTools.getBytesPerPixel(pixelType);
        if (bpp == 1) {
            writer.setColorModel(luts[currentChannel]);
        } else if (bpp == 2) {
            int lutSize = luts[currentChannel].getMapSize();
            byte[][] lut = new byte[3][lutSize];
            luts[currentChannel].getReds(lut[0]);
            luts[currentChannel].getGreens(lut[1]);
            luts[currentChannel].getBlues(lut[2]);

            short[][] newLut = new short[3][65536];
            int bins = newLut[0].length / lut[0].length;
            for (int c = 0; c < newLut.length; c++) {
                for (int q = 0; q < newLut[c].length; q++) {
                    int index = q / bins;
                    newLut[c][q] = (short) ((lut[c][index] * lut[0].length) + (q % bins));
                }
            }

            writer.setColorModel(new Index16ColorModel(16, newLut[0].length, newLut, littleEndian));
        }
    } else {
        writer.setColorModel(proc.getColorModel());
    }
}

// Helper classes
private static class ExportContext {
    String outputFile;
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

private static class ExportData {
    final int pixelType;
    final int channels;
    final String xml;
    
    ExportData(int pixelType, int channels, String xml) {
        this.pixelType = pixelType;
        this.channels = channels;
        this.xml = xml;
    }
}

private static class MetadataContext {
    final OMEXMLService service;
    final IMetadata store;
    
    MetadataContext(OMEXMLService service, IMetadata store) {
        this.service = service;
        this.store = store;
    }
}

private static class FileDialogResult {
    final boolean cancelled;
    final String filePath;
    final File selectedFile;
    final String directory;
    final String fileName;
    
    FileDialogResult(boolean cancelled, String filePath, File selectedFile, String directory, String fileName) {
        this.cancelled = cancelled;
        this.filePath = filePath;
        this.selectedFile = selectedFile;
        this.directory = directory;
        this.fileName = fileName;
    }
}