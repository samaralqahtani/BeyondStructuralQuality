public void run() {
    ExportContext context = initializeContext();
    if (context == null) return;
    
    handleMacroArguments(context);
    handleWindowlessMode(context);
    handleFileSelection(context);
    handleSplitOptions(context);
    processAndExport(context);
}

private ExportContext initializeContext() {
    return new ExportContext();
}

private void handleMacroArguments(ExportContext context) {
    if (plugin.arg != null) {
        parseMacroArguments(context);
        plugin.arg = null;
    }
    
    if (context.outfile == null) {
        String options = Macro.getOptions();
        if (options != null) {
            String save = Macro.getValue(options, "save", null);
            if (save != null) context.outfile = save;
        }
    }
}

private void parseMacroArguments(ExportContext context) {
    context.outfile = Macro.getValue(plugin.arg, "outfile", null);
    
    String z = Macro.getValue(plugin.arg, "splitZ", null);
    String c = Macro.getValue(plugin.arg, "splitC", null);
    String t = Macro.getValue(plugin.arg, "splitT", null);
    String zeroPad = Macro.getValue(plugin.arg, "padded", null);
    String sr = Macro.getValue(plugin.arg, "saveRoi", null);
    context.compression = Macro.getValue(plugin.arg, "compression", null);
    String id = Macro.getValue(plugin.arg, "imageid", null);
    
    context.splitZ = z == null ? null : Boolean.valueOf(z);
    context.splitC = c == null ? null : Boolean.valueOf(c);
    context.splitT = t == null ? null : Boolean.valueOf(t);
    context.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
    context.saveRoi = sr == null ? null : Boolean.valueOf(sr);
    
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
        context.windowless = Boolean.valueOf(w);
    }
    
    String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
    context.noLookupTables = Boolean.valueOf(lut);
}

private void handleWindowlessMode(ExportContext context) {
    if (context.windowless && (context.outfile == null || context.outfile.length() == 0)) {
        createTemporaryFile(context);
    }
}

private void createTemporaryFile(ExportContext context) {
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
        
        context.outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", context.outfile);
        IJ.log("exporter outputfile " + context.outfile);
    } catch (Exception e) {
        // fall back to window mode
    } finally {
        if (tmp != null) tmp.delete();
    }
}

private void handleFileSelection(ExportContext context) {
    if (context.outfile == null || context.outfile.length() == 0) {
        selectOutputFile(context);
    }
    
    if (context.selectedFile != null) {
        context.outfile = context.selectedFile.getAbsolutePath();
    } else {
        context.selectedFile = new File(context.outfile);
    }
}

private void selectOutputFile(ExportContext context) {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));
    
    setDefaultFileFilter(fc);
    
    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return;
    }
    
    context.selectedFile = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(context.selectedFile);
    
    if (context.selectedFile.exists()) {
        handleExistingFile(fc, context);
    } else {
        ensureFileNameMatchesFilter(fc, context, name);
    }
    
    if (context.selectedFile == null) {
        Macro.abort();
    } else {
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir + name);
    }
    
    if (dir == null || name == null) return;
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

private void handleExistingFile(JFileChooser fc, ExportContext context) {
    int ret = JOptionPane.showConfirmDialog(fc,
            "The file " + context.selectedFile.getName() + " already exists. \n" +
                    "Would you like to replace it?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    if (ret != JOptionPane.OK_OPTION) context.selectedFile = null;
}

private void ensureFileNameMatchesFilter(JFileChooser fc, ExportContext context, String name) {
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
        
        context.selectedFile = fc.getSelectedFile();
        String filePath = context.selectedFile.getAbsolutePath();
        if (!filePath.endsWith("." + ext[0])) {
            context.selectedFile = new File(filePath + '.' + ext[0]);
        }
        
        if (context.selectedFile.exists()) {
            int ret1 = JOptionPane.showConfirmDialog(fc,
                    "The file " + context.selectedFile.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret1 != JOptionPane.OK_OPTION) context.selectedFile = null;
        }
    }
}

private void handleSplitOptions(ExportContext context) {
    if (context.windowless) {
        setDefaultSplitOptions(context);
    }
    
    if (context.splitZ == null || context.splitC == null || context.splitT == null) {
        promptForSplitOptions(context);
    }
}

private void setDefaultSplitOptions(ExportContext context) {
    if (context.splitZ == null) context.splitZ = Boolean.FALSE;
    if (context.splitC == null) context.splitC = Boolean.FALSE;
    if (context.splitT == null) context.splitT = Boolean.FALSE;
    if (context.padded == null) context.padded = Boolean.FALSE;
    if (context.noLookupTables == null) context.noLookupTables = false;
}

private void promptForSplitOptions(ExportContext context) {
    GenericDialog multiFile = new GenericDialog("Bio-Formats Exporter - Multiple Files");
    multiFile.addCheckbox("Write_each_Z_section to a separate file", false);
    multiFile.addCheckbox("Write_each_timepoint to a separate file", false);
    multiFile.addCheckbox("Write_each_channel to a separate file", false);
    multiFile.addCheckbox("Use zero padding for filename indexes", false);
    multiFile.addCheckbox("Do_not_save_lookup_tables", false);
    
    Vector checkboxes = multiFile.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
    multiFile.showDialog();
    
    context.splitZ = multiFile.getNextBoolean();
    context.splitT = multiFile.getNextBoolean();
    context.splitC = multiFile.getNextBoolean();
    context.padded = multiFile.getNextBoolean();
    context.noLookupTables = multiFile.getNextBoolean();
    
    if (multiFile.wasCanceled()) return;
}

private void processAndExport(ExportContext context) {
    try (IFormatWriter w = new ImageWriter().getWriter(context.outfile)) {
        ExportProcessor processor = new ExportProcessor(w, imp, context);
        processor.processAndExport();
    } catch (FormatException e) {
        WindowTools.reportException(e);
    } catch (IOException e) {
        WindowTools.reportException(e);
    }
}

// Inner class to hold context data
private static class ExportContext {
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

// Inner class to handle the complex export processing
private class ExportProcessor {
    private final IFormatWriter writer;
    private final ImagePlus imagePlus;
    private final ExportContext context;
    private int pixelType;
    private int channels = 1;
    private IMetadata store;
    private OMEXMLService service;
    
    public ExportProcessor(IFormatWriter writer, ImagePlus imagePlus, ExportContext context) {
        this.writer = writer;
        this.imagePlus = imagePlus;
        this.context = context;
        determinePixelType();
    }
    
    private void determinePixelType() {
        switch (imagePlus.getType()) {
            case ImagePlus.GRAY8:
            case ImagePlus.COLOR_256:
                pixelType = FormatTools.UINT8;
                break;
            case ImagePlus.COLOR_RGB:
                channels = 3;
                pixelType = FormatTools.UINT8;
                break;
            case ImagePlus.GRAY16:
                pixelType = FormatTools.UINT16;
                break;
            case ImagePlus.GRAY32:
                pixelType = FormatTools.FLOAT;
                break;
        }
    }
    
    public void processAndExport() throws FormatException, IOException {
        setupMetadata();
        prepareStore();
        configurePixels();
        setupLUTs();
        setupCalibration();
        handleStackSizeMismatch();
        processOriginalMetadata();
        setAnimationRate();
        String[] outputFiles = generateOutputFiles();
        prepareWriterSettings(outputFiles);
        validatePixelType();
        handleCompressionSelection();
        checkExistingFiles(outputFiles);
        performExport(outputFiles);
    }
    
    private void setupMetadata() {
        FileInfo fi = imagePlus.getOriginalFileInfo();
        String xml = fi == null ? null : fi.description == null ? null :
                fi.description.indexOf("xml") == -1 ? null : fi.description;
        
        try {
            ServiceFactory factory = new ServiceFactory();
            service = factory.getInstance(OMEXMLService.class);
            store = service.createOMEXMLMetadata(xml);
        } catch (DependencyException | ServiceException de) {
        }
        
        if (store == null) IJ.error("OME-XML Java library not found.");
    }
    
    private void prepareStore() {
        OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
        if (root.sizeOfROIList() > 0) {
            while (root.sizeOfROIList() > 0) {
                ROI roi = root.getROI(0);
                root.removeROI(roi);
            }
            store.setRoot(root);
        }
    }
    
    private void configurePixels() {
        store.setPixelsSizeX(new PositiveInteger(imagePlus.getWidth()), 0);
        store.setPixelsSizeY(new PositiveInteger(imagePlus.getHeight()), 0);
        store.setPixelsSizeZ(new PositiveInteger(imagePlus.getNSlices()), 0);
        store.setPixelsSizeC(new PositiveInteger(channels * imagePlus.getNChannels()), 0);
        store.setPixelsSizeT(new PositiveInteger(imagePlus.getNFrames()), 0);
        
        try {
            service.removeChannels(service.getOMEMetadata(store), 0, imagePlus.getNChannels());
        } catch (ServiceException e) {
        }
        
        if (store.getImageID(0) == null) {
            store.setImageID(MetadataTools.createLSID("Image", 0), 0);
        }
        if (store.getPixelsID(0) == null) {
            store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
        }
    }
    
    private void setupLUTs() {
        LUT[] luts = new LUT[imagePlus.getNChannels()];
        for (int c = 0; c < imagePlus.getNChannels(); c++) {
            if (c >= store.getChannelCount(0) || store.getChannelID(0, c) == null) {
                String lsid = MetadataTools.createLSID("Channel", 0, c);
                store.setChannelID(lsid, 0, c);
            }
            store.setChannelSamplesPerPixel(new PositiveInteger(channels), 0, c);
            
            if (imagePlus instanceof CompositeImage) {
                luts[c] = ((CompositeImage) imagePlus).getChannelLut(c + 1);
            }
        }
    }
    
    private void setupCalibration() {
        Calibration cal = imagePlus.getCalibration();
        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
        store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
    }
    
    private void handleStackSizeMismatch() {
        if (imagePlus.getImageStackSize() !=
                imagePlus.getNChannels() * imagePlus.getNSlices() * imagePlus.getNFrames()) {
            if (!context.windowless) {
                IJ.showMessageWithCancel("Bio-Formats Exporter Warning",
                        "The number of planes in the stack (" + imagePlus.getImageStackSize() +
                                ") does not match the number of expected planes (" +
                                (imagePlus.getNChannels() * imagePlus.getNSlices() * imagePlus.getNFrames()) + ")." +
                                "\nIf you select 'OK', only " + imagePlus.getImageStackSize() +
                                " planes will be exported. If you wish to export all of the " +
                                "planes,\nselect 'Cancel' and convert the Image5D window " +
                                "to a stack.");
            }
            store.setPixelsSizeZ(new PositiveInteger(imagePlus.getImageStackSize()), 0);
            store.setPixelsSizeC(new PositiveInteger(1), 0);
            store.setPixelsSizeT(new PositiveInteger(1), 0);
        }
    }
    
    private void processOriginalMetadata() {
        Object info = imagePlus.getProperty("Info");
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
                        
                        if (key.endsWith("BitsPerPixel")) {
                            writer.setValidBitsPerPixel(Integer.parseInt(value));
                        }
                    }
                }
            }
        }
        
        try {
            service.populateOriginalMetadata(service.getOMEMetadata(store), originalMetadata);
        } catch (ServiceException e) {
            IJ.log("Could not populate original metadata");
            IJ.log(DebugTools.getStackTrace(e));
        }
    }
    
    private void setAnimationRate() {
        Calibration cal = imagePlus.getCalibration();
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
    
    private String[] generateOutputFiles() {
        String[] outputFiles = new String[]{context.outfile};
        int sizeZ = store.getPixelsSizeZ(0).getValue();
        int sizeC = store.getPixelsSizeC(0).getValue();
        int sizeT = store.getPixelsSizeT(0).getValue();
        
        if (context.splitZ || context.splitC || context.splitT) {
            int nFiles = 1;
            if (context.splitZ) nFiles *= sizeZ;
            if (context.splitC) nFiles *= sizeC;
            if (context.splitT) nFiles *= sizeT;
            
            outputFiles = new String[nFiles];
            int dot = context.outfile.indexOf(".", context.outfile.lastIndexOf(File.separator));
            String base = context.outfile.substring(0, dot);
            String ext = context.outfile.substring(dot);
            
            int nextFile = 0;
            for (int t = 0; t < (context.splitT ? sizeT : 1); t++) {
                for (int z = 0; z < (context.splitZ ? sizeZ : 1); z++) {
                    for (int c = 0; c < (context.splitC ? sizeC : 1); c++) {
                        int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                        String pattern = base + (context.splitZ ? "_Z%z" : "") + (context.splitC ? "_C%c" : "") + (context.splitT ? "_T%t" : "") + ext;
                        outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, context.padded);
                    }
                }
            }
        }
        
        return outputFiles;
    }
    
    private void prepareWriterSettings(String[] outputFiles) {
        int sizeZ = store.getPixelsSizeZ(0).getValue();
        int sizeC = store.getPixelsSizeC(0).getValue();
        int sizeT = store.getPixelsSizeT(0).getValue();
        
        if (!writer.getFormat().startsWith("OME")) {
            if (context.splitZ) store.setPixelsSizeZ(new PositiveInteger(1), 0);
            if (context.splitC) store.setPixelsSizeC(new PositiveInteger(1), 0);
            if (context.splitT) store.setPixelsSizeT(new PositiveInteger(1), 0);
        }
    }
    
    private void validatePixelType() {
        ImageProcessor proc = imagePlus.getImageStack().getProcessor(1);
        Image firstImage = proc.createImage();
        firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
        int thisType = AWTImageTools.getPixelType((BufferedImage) firstImage);
        
        if (proc instanceof ColorProcessor) {
            thisType = FormatTools.UINT8;
        } else if (proc instanceof ShortProcessor) {
            thisType = FormatTools.UINT16;
        }
        
        boolean notSupportedType = !writer.isSupportedType(thisType);
        if (notSupportedType) {
            IJ.error("Pixel type (" + FormatTools.getPixelTypeString(thisType) +
                    ") not supported by this format.");
        }
    }
    
    private void handleCompressionSelection() {
        String[] codecs = writer.getCompressionTypes();
        ImageProcessor proc = imagePlus.getImageStack().getProcessor(1);
        Image firstImage = proc.createImage();
        firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
        int thisType = AWTImageTools.getPixelType((BufferedImage) firstImage);
        
        if (proc instanceof ColorProcessor) {
            thisType = FormatTools.UINT8;
        } else if (proc instanceof ShortProcessor) {
            thisType = FormatTools.UINT16;
        }
        
        boolean notSupportedType = !writer.isSupportedType(thisType);
        if (notSupportedType) {
            IJ.error("Pixel type (" + FormatTools.getPixelTypeString(thisType) +
                    ") not supported by this format.");
            return;
        }
        
        if (codecs != null && codecs.length > 1) {
            boolean selected = false;
            if (context.compression != null) {
                for (int i = 0; i < codecs.length; i++) {
                    if (codecs[i].equals(context.compression)) {
                        selected = true;
                        break;
                    }
                }
            }
            if (!selected && !context.windowless) {
                GenericDialog gd = new GenericDialog("Bio-Formats Exporter Options");
                gd.addChoice("Compression type: ", codecs, codecs[0]);
                if (context.saveRoi != null) {
                    gd.addCheckbox("Export ROIs", context.saveRoi.booleanValue());
                } else {
                    gd.addCheckbox("Export ROIs", true);
                }
                gd.showDialog();
                context.saveRoi = gd.getNextBoolean();
                
                if (gd.wasCanceled()) return;
                context.compression = gd.getNextChoice();
            }
        }
    }
    
    private void checkExistingFiles(String[] outputFiles) {
        boolean in = false;
        if (outputFiles.length > 1) {
            for (int i = 0; i < outputFiles.length; i++) {
                if (new File(outputFiles[i]).exists()) {
                    IJ.error(outputFiles[i] + " already exists");
                    in = true;
                    break;
                }
            }
        }
        
        if (in && !context.windowless) {
            int ret1 = JOptionPane.showConfirmDialog(null,
                    "Some files already exist. \n" +
                            "Would you like to replace them?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret1 != JOptionPane.OK_OPTION) {
                return;
            }
            // Delete the files overwrite does not correctly work
            for (int i = 0; i < outputFiles.length; i++) {
                new File(outputFiles[i]).delete();
            }
        } else if (in) {
            IJ.error("Some files already exist; delete them and try again.");
            return;
        }
    }
    
    private void performExport(String[] outputFiles) throws FormatException, IOException {
        if (context.selectedFile != null) context.selectedFile.delete();
        
        if (context.compression != null) {
            writer.setCompression(context.compression);
        }
        
        if (context.saveRoi != null && context.saveRoi.booleanValue()) {
            ROIHandler.saveROIs(store);
        }
        
        writer.setMetadataRetrieve(store);
        
        int size = imagePlus.getImageStackSize();
        ImageStack is = imagePlus.getImageStack();
        boolean doStack = writer.canDoStacks() && size > 1;
        int start = doStack ? 0 : imagePlus.getCurrentSlice() - 1;
        int end = doStack ? size : start + 1;
        
        boolean littleEndian = getLittleEndianSetting();
        byte[] plane = null;
        writer.setInterleaved(false);
        
        int[] no = new int[outputFiles.length];
        int sizeZ = store.getPixelsSizeZ(0).getValue();
        int sizeC = store.getPixelsSizeC(0).getValue();
        int sizeT = store.getPixelsSizeT(0).getValue();
        
        LUT[] luts = new LUT[imagePlus.getNChannels()];
        for (int c = 0; c < imagePlus.getNChannels(); c++) {
            if (imagePlus instanceof CompositeImage) {
                luts[c] = ((CompositeImage) imagePlus).getChannelLut(c + 1);
            }
        }
        
        for (int i = start; i < end; i++) {
            if (doStack) {
                BF.status(false, "Saving plane " + (i + 1) + "/" + size);
                BF.progress(false, i, size);
            } else {
                BF.status(false, "Saving image");
            }
            
            ImageProcessor proc = is.getProcessor(i + 1);
            if (proc instanceof RecordedImageProcessor) {
                proc = ((RecordedImageProcessor) proc).getChild();
            }
            
            plane = processImagePlane(proc, littleEndian, applyCalibrationFunction());
            
            int fileIndex = getFileIndex(doStack, i, sizeZ, sizeC, sizeT);
            
            if (plane != null) {
                writer.changeOutputFile(outputFiles[fileIndex]);
                int currentChannel = FormatTools.getZCTCoords(
                        ORDER, sizeZ, sizeC, sizeT, imagePlus.getStackSize(), i)[1];
                
                if (!proc.isDefaultLut() && (context.noLookupTables == null || !context.noLookupTables)) {
                    handleColorModel(writer, proc, luts, currentChannel, littleEndian);
                }
                writer.saveBytes(no[fileIndex]++, plane);
            }
        }
        writer.close();
    }
    
    private boolean getLittleEndianSetting() {
        boolean littleEndian = false;
        if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
            littleEndian = !writer.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
        } else if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
            littleEndian = !writer.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
        }
        return littleEndian;
    }
    
    private boolean applyCalibrationFunction() {
        try {
            int originalType = -1;
            if (store.getPixelsType(0) != null) {
                originalType = FormatTools.pixelTypeFromString(
                        store.getPixelsType(0).toString());
            }
            return FormatTools.isSigned(originalType);
        } catch (EnumerationException e) {
            return false;
        }
    }
    
    private byte[] processImagePlane(ImageProcessor proc, boolean littleEndian, boolean applyCalibration) {
        int x = proc.getWidth();
        int y = proc.getHeight();
        
        if (proc instanceof ByteProcessor) {
            return processBytePlane((ByteProcessor) proc, applyCalibration);
        } else if (proc instanceof ShortProcessor) {
            return processShortPlane((ShortProcessor) proc, littleEndian, applyCalibration);
        } else if (proc instanceof FloatProcessor) {
            return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
        } else if (proc instanceof ColorProcessor) {
            return processColorPlane((ColorProcessor) proc, x, y);
        }
        return null;
    }
    
    private byte[] processBytePlane(ByteProcessor proc, boolean applyCalibration) {
        if (applyCalibration) {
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
    
    private byte[] processShortPlane(ShortProcessor proc, boolean littleEndian, boolean applyCalibration) {
        short[] pixels = (short[]) proc.getPixels();
        if (applyCalibration) {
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
    
    private byte[] processColorPlane(ColorProcessor proc, int x, int y) {
        byte[][] pix = new byte[3][x * y];
        proc.getRGB(pix[0], pix[1], pix[2]);
        byte[] plane = new byte[3 * x * y];
        System.arraycopy(pix[0], 0, plane, 0, x * y);
        System.arraycopy(pix[1], 0, plane, x * y, x * y);
        System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);
        return plane;
    }
    
    private int getFileIndex(boolean doStack, int planeIndex, int sizeZ, int sizeC, int sizeT) {
        if (!doStack) return 0;
        
        int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, 
                sizeZ * sizeC * sizeT, planeIndex);
        int realZ = sizeZ;
        int realC = sizeC;
        int realT = sizeT;
        
        if (!context.splitZ) {
            coords[0] = 0;
            realZ = 1;
        }
        if (!context.splitC) {
            coords[1] = 0;
            realC = 1;
        }
        if (!context.splitT) {
            coords[2] = 0;
            realT = 1;
        }
        
        return FormatTools.getIndex(ORDER, realZ, realC, realT,
                realZ * realC * realT, coords[0], coords[1], coords[2]);
    }
    
    private void handleColorModel(IFormatWriter writer, ImageProcessor proc, LUT[] luts, 
                                  int currentChannel, boolean littleEndian) throws FormatException {
        int thisType = AWTImageTools.getPixelType((BufferedImage) proc.createImage());
        if (proc instanceof ColorProcessor) {
            thisType = FormatTools.UINT8;
        } else if (proc instanceof ShortProcessor) {
            thisType = FormatTools.UINT16;
        }
        
        if (luts[currentChannel] != null) {
            int bpp = FormatTools.getBytesPerPixel(thisType);
            if (bpp == 1) {
                writer.setColorModel(luts[currentChannel]);
            } else if (bpp == 2) {
                handle16BitColorModel(writer, luts[currentChannel], littleEndian);
            }
        } else {
            writer.setColorModel(proc.getColorModel());
        }
    }
    
    private void handle16BitColorModel(IFormatWriter writer, LUT lut, boolean littleEndian) 
            throws FormatException {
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
}