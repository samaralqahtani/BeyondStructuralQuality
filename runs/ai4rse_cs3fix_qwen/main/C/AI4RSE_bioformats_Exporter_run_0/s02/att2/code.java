public void run() {
    ExportParameters params = parseParameters();
    if (params == null) return;

    File outputFile = getOutputFile(params);
    if (outputFile == null) return;

    params = updateParametersForWindowlessMode(params);

    if (!promptForSplitOptions(params)) return;

    try (IFormatWriter writer = createWriter(params.outfile)) {
        ExportContext context = prepareExportContext(writer, params);
        if (context == null) return;

        String[] outputFiles = generateOutputFiles(params, context);
        
        if (!validateAndPrepareOutputFiles(outputFiles, params.windowless)) return;

        performExport(writer, params, context, outputFiles);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseParameters() {
    ExportParameters params = new ExportParameters();
    params.windowless = Boolean.FALSE;
    
    if (plugin.arg != null) {
        parseMacroArguments(params);
        plugin.arg = null;
    }
    
    if (params.outfile == null) {
        params.outfile = parseMacroOptions();
    }
    
    return params;
}

private void parseMacroArguments(ExportParameters params) {
    params.outfile = Macro.getValue(plugin.arg, "outfile", null);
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

private String parseMacroOptions() {
    String options = Macro.getOptions();
    if (options != null) {
        String save = Macro.getValue(options, "save", null);
        if (save != null) return save;
    }
    return null;
}

private File getOutputFile(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        return createTemporaryFile();
    }
    
    if (params.outfile == null || params.outfile.length() == 0) {
        return showSaveDialog();
    }
    
    return new File(params.outfile);
}

private File createTemporaryFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        File tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        
        cleanupExistingTempFile(p, n);
        
        String outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        
        tmp.delete();
        return new File(outfile);
    } catch (Exception e) {
        return null; // fall back to window mode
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
    
    File selectedFile = fc.getSelectedFile();
    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(selectedFile);
    
    if (handleFileExists(selectedFile, fc, dir, name)) {
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir + name);
        return new File(dir, name);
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

private boolean handleFileExists(File f, JFileChooser fc, String dir, String name) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret == JOptionPane.OK_OPTION;
    } else {
        return ensureCorrectExtension(f, fc, name);
    }
}

private boolean ensureCorrectExtension(File f, JFileChooser fc, String name) {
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
            f = new File(filePath + '.' + ext[0]);
        }
        if (f.exists()) {
            int ret1 = JOptionPane.showConfirmDialog(fc,
                    "The file " + f.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            return ret1 == JOptionPane.OK_OPTION;
        }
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
        
        return !multiFile.wasCanceled();
    }
    return true;
}

private IFormatWriter createWriter(String outfile) throws FormatException {
    IFormatWriter w = new ImageWriter().getWriter(outfile);
    w.setWriteSequentially(true);
    return w;
}

private ExportContext prepareExportContext(IFormatWriter writer, ExportParameters params) 
        throws FormatException, DependencyException, ServiceException {
    ExportContext context = new ExportContext();
    
    determinePixelType(context);
    context.title = imp.getTitle();
    
    FileInfo fi = imp.getOriginalFileInfo();
    String xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;

    setupMetadata(context, xml);
    if (context.store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    prepareMetadata(context, xml, writer);
    setupImageDimensions(context);
    setupCalibration(context);
    
    return context;
}

private void determinePixelType(ExportContext context) {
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

private void setupMetadata(ExportContext context, String xml) 
        throws DependencyException, ServiceException {
    try {
        ServiceFactory factory = new ServiceFactory();
        context.service = factory.getInstance(OMEXMLService.class);
        context.store = context.service.createOMEXMLMetadata(xml);
    } catch (DependencyException | ServiceException e) {
        // Handle silently
    }
}

private void prepareMetadata(ExportContext context, String xml, IFormatWriter writer) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) context.store.getRoot();
    clearROIs(root, context.store);
    
    if (xml != null && context.store.getImageCount() > 1) {
        adjustForMultipleSeries(context, root);
    }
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

private void adjustForMultipleSeries(ExportContext context, OMEXMLMetadataRoot root) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(context);
    
    int series = selectBestSeries(matchingSeries);
    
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
    ArrayList<Integer> matchingSeries = new ArrayList<Integer>();
    for (int series = 0; series < context.store.getImageCount(); series++) {
        String type = context.store.getPixelsType(series).toString();
        int pixelType = FormatTools.pixelTypeFromString(type);
        if (pixelType == context.ptype) {
            String imageName = context.store.getImageName(series);
            if (context.title.indexOf(imageName) >= 0) {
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

private void setupImageDimensions(ExportContext context) {
    context.store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    context.store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    context.store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    context.store.setPixelsSizeC(new PositiveInteger(context.channels * imp.getNChannels()), 0);
    context.store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);

    if (context.store.getImageID(0) == null) {
        context.store.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (context.store.getPixelsID(0) == null) {
        context.store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private void setupCalibration(ExportContext context) {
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
            context.applyCalibrationFunction = true;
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

private String[] generateOutputFiles(ExportParameters params, ExportContext context) {
    String[] outputFiles = new String[]{params.outfile};
    
    int sizeZ = context.store.getPixelsSizeZ(0).getValue();
    int sizeC = context.store.getPixelsSizeC(0).getValue();
    int sizeT = context.store.getPixelsSizeT(0).getValue();

    if (params.splitZ || params.splitC || params.splitT) {
        outputFiles = createSplitOutputFiles(params, context, sizeZ, sizeC, sizeT);
    }
    
    return outputFiles;
}

private String[] createSplitOutputFiles(ExportParameters params, ExportContext context, 
                                       int sizeZ, int sizeC, int sizeT) {
    int nFiles = calculateNumberOfFiles(params, sizeZ, sizeC, sizeT);
    
    String[] outputFiles = new String[nFiles];
    
    int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
    String base = params.outfile.substring(0, dot);
    String ext = params.outfile.substring(dot);
    
    populateOutputFiles(params, context, outputFiles, sizeZ, sizeC, sizeT, base, ext);
    
    return outputFiles;
}

private int calculateNumberOfFiles(ExportParameters params, int sizeZ, int sizeC, int sizeT) {
    int nFiles = 1;
    if (params.splitZ) nFiles *= sizeZ;
    if (params.splitC) nFiles *= sizeC;
    if (params.splitT) nFiles *= sizeT;
    return nFiles;
}

private void populateOutputFiles(ExportParameters params, ExportContext context,
                                String[] outputFiles, int sizeZ, int sizeC, int sizeT,
                                String base, String ext) {
    int nextFile = 0;
    for (int t = 0; t < (params.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (params.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (params.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (params.splitZ ? "_Z%z" : "") + (params.splitC ? "_C%c" : "") + (params.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, context.store, pattern, params.padded);
            }
        }
    }
}

private boolean validateAndPrepareOutputFiles(String[] outputFiles, boolean windowless) {
    boolean in = checkForExistingFiles(outputFiles);
    
    if (in && !windowless) {
        return confirmOverwrite();
    } else if (in) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }
    
    return true;
}

private boolean checkForExistingFiles(String[] outputFiles) {
    for (int i = 0; i < outputFiles.length; i++) {
        if (new File(outputFiles[i]).exists()) {
            return true;
        }
    }
    return false;
}

private boolean confirmOverwrite() {
    int ret1 = JOptionPane.showConfirmDialog(null,
            "Some files already exist. \n" +
                    "Would you like to replace them?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    return ret1 == JOptionPane.OK_OPTION;
}

private void performExport(IFormatWriter writer, ExportParameters params, 
                          ExportContext context, String[] outputFiles) 
        throws FormatException, IOException {
    setupWriterOptions(writer, params, context);
    
    String[] codecs = writer.getCompressionTypes();
    if (codecs != null && codecs.length > 1) {
        handleCompressionSelection(writer, params, codecs);
    }
    
    if (params.compression != null) {
        writer.setCompression(params.compression);
    }
    
    if (params.saveRoi != null && params.saveRoi.booleanValue()) {
        ROIHandler.saveROIs(context.store);
    }
    
    writer.setMetadataRetrieve(context.store);
    
    saveImageSlices(writer, params, context, outputFiles);
}

private void setupWriterOptions(IFormatWriter writer, ExportParameters params, ExportContext context) 
        throws FormatException {
    int sizeZ = context.store.getPixelsSizeZ(0).getValue();
    int sizeC = context.store.getPixelsSizeC(0).getValue();
    int sizeT = context.store.getPixelsSizeT(0).getValue();
    
    if (!writer.getFormat().startsWith("OME")) {
        if (params.splitZ) context.store.setPixelsSizeZ(new PositiveInteger(1), 0);
        if (params.splitC) context.store.setPixelsSizeC(new PositiveInteger(1), 0);
        if (params.splitT) context.store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void handleCompressionSelection(IFormatWriter writer, ExportParameters params, String[] codecs) {
    boolean selected = false;
    if (params.compression != null) {
        for (String codec : codecs) {
            if (codec.equals(params.compression)) {
                selected = true;
                break;
            }
        }
    }
    
    if (!selected && !params.windowless) {
        GenericDialog gd = new GenericDialog("Bio-Formats Exporter Options");
        gd.addChoice("Compression type: ", codecs, codecs[0]);
        if (params.saveRoi != null) {
            gd.addCheckbox("Export ROIs", params.saveRoi.booleanValue());
        } else {
            gd.addCheckbox("Export ROIs", true);
        }
        gd.showDialog();
        params.saveRoi = gd.getNextBoolean();

        if (!gd.wasCanceled()) {
            params.compression = gd.getNextChoice();
        }
    }
}

private void saveImageSlices(IFormatWriter writer, ExportParameters params, 
                            ExportContext context, String[] outputFiles) 
        throws FormatException, IOException {
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;

    boolean littleEndian = getLittleEndianSetting(writer);
    byte[] plane = null;
    writer.setInterleaved(false);

    int[] no = new int[outputFiles.length];
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, size);
        ImageProcessor proc = is.getProcessor(i + 1);

        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }

        plane = processImagePlane(proc, littleEndian, context.applyCalibrationFunction, plane);
        
        int fileIndex = getFileIndex(doStack, i, params, context, size);
        
        if (isValidPixelType(writer)) {
            writer.changeOutputFile(outputFiles[fileIndex]);
            saveWithColorModel(writer, proc, params, context, no, fileIndex, plane, littleEndian);
        }
    }
    writer.close();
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

private void updateProgress(boolean doStack, int i, int size) {
    if (doStack) {
        BF.status(false, "Saving plane " + (i + 1) + "/" + size);
        BF.progress(false, i, size);
    } else {
        BF.status(false, "Saving image");
    }
}

private byte[] processImagePlane(ImageProcessor proc, boolean littleEndian, 
                                boolean applyCalibrationFunction, byte[] plane) {
    int x = proc.getWidth();
    int y = proc.getHeight();

    if (proc instanceof ByteProcessor) {
        plane = processByteProcessor((ByteProcessor) proc, applyCalibrationFunction, plane);
    } else if (proc instanceof ShortProcessor) {
        plane = processShortProcessor((ShortProcessor) proc, littleEndian, applyCalibrationFunction, plane);
    } else if (proc instanceof FloatProcessor) {
        plane = DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        plane = processColorProcessor((ColorProcessor) proc, x, y);
    }
    
    return plane;
}

private byte[] processByteProcessor(ByteProcessor proc, boolean applyCalibrationFunction, byte[] plane) {
    if (applyCalibrationFunction) {
        byte[] pixels = (byte[]) proc.getPixels();
        plane = new byte[pixels.length];
        float[] calibration = proc.getCalibrationTable();
        for (int pixel = 0; pixel < pixels.length; pixel++) {
            plane[pixel] = (byte) calibration[pixels[pixel] & 0xff];
        }
    } else {
        plane = (byte[]) proc.getPixels();
    }
    return plane;
}

private byte[] processShortProcessor(ShortProcessor proc, boolean littleEndian, 
                                    boolean applyCalibrationFunction, byte[] plane) {
    short[] pixels = (short[]) proc.getPixels();
    if (applyCalibrationFunction) {
        plane = new byte[pixels.length * 2];
        float[] calibration = proc.getCalibrationTable();
        for (int pixel = 0; pixel < pixels.length; pixel++) {
            short v = (short) calibration[pixels[pixel] & 0xffff];
            DataTools.unpackBytes(v, plane, pixel * 2, 2, littleEndian);
        }
    } else {
        plane = DataTools.shortsToBytes(pixels, littleEndian);
    }
    return plane;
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

private int getFileIndex(boolean doStack, int i, ExportParameters params, 
                         ExportContext context, int size) {
    int fileIndex = 0;
    if (doStack) {
        int[] coords = FormatTools.getZCTCoords(ORDER, context.sizeZ, context.sizeC, context.sizeT, size, i);
        int realZ = params.splitZ ? context.sizeZ : 1;
        int realC = params.splitC ? context.sizeC : 1;
        int realT = params.splitT ? context.sizeT : 1;

        if (!params.splitZ) coords[0] = 0;
        if (!params.splitC) coords[1] = 0;
        if (!params.splitT) coords[2] = 0;
        
        fileIndex = FormatTools.getIndex(ORDER, realZ, realC, realT,
                realZ * realC * realT, coords[0], coords[1], coords[2]);
    }
    return fileIndex;
}

private boolean isValidPixelType(IFormatWriter writer) {
    ImageProcessor proc = imp.getImageStack().getProcessor(1);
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
        return false;
    }
    return true;
}

private void saveWithColorModel(IFormatWriter writer, ImageProcessor proc, ExportParameters params,
                               ExportContext context, int[] no, int fileIndex, byte[] plane, 
                               boolean littleEndian) throws FormatException {
    int currentChannel = getCurrentChannel(context);
    
    if (shouldSaveLookupTable(proc, params, currentChannel)) {
        saveColorModel(writer, proc, context, currentChannel, littleEndian);
    }
    
    writer.saveBytes(no[fileIndex]++, plane);
}

private int getCurrentChannel(ExportContext context) {
    return FormatTools.getZCTCoords(ORDER, context.sizeZ, context.sizeC, context.sizeT, 
            imp.getStackSize(), 0)[1];
}

private boolean shouldSaveLookupTable(ImageProcessor proc, ExportParameters params, int currentChannel) {
    return !proc.isDefaultLut() && (params.noLookupTables == null || !params.noLookupTables);
}

private void saveColorModel(IFormatWriter writer, ImageProcessor proc, ExportContext context,
                           int currentChannel, boolean littleEndian) throws FormatException {
    // Implementation would go here
}

// Helper classes to reduce parameter passing
private static class ExportParameters {
    String outfile;
    Boolean splitZ;
    Boolean splitC;
    Boolean splitT;
    Boolean padded;
    Boolean saveRoi;
    String compression;
    Boolean noLookupTables;
    Boolean windowless;
}

private static class ExportContext {
    int ptype;
    int channels = 1;
    String title;
    OMEXMLService service;
    IMetadata store;
    boolean applyCalibrationFunction = false;
    int sizeZ, sizeC, sizeT;
}