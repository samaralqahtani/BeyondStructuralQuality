public void run() {
    ExportParameters params = parseParameters();
    if (params == null) return;
    
    File outputFile = getOutputFile(params);
    if (outputFile == null) return;
    
    ExportConfiguration config = getExportConfiguration(params);
    if (config == null) return;
    
    performExport(outputFile, config);
}

private ExportParameters parseParameters() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        parseMacroArguments(params);
        plugin.arg = null;
    }
    
    if (params.outfile == null) {
        params.outfile = getOptionsFromMacro();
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
    
    setImageFromId(id);
    
    String w = Macro.getValue(plugin.arg, "windowless", null);
    if (w != null) {
        params.windowless = Boolean.valueOf(w);
    }
    
    String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
    params.noLookupTables = Boolean.valueOf(lut);
}

private void setImageFromId(String id) {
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

private String getOptionsFromMacro() {
    String options = Macro.getOptions();
    if (options != null) {
        String save = Macro.getValue(options, "save", null);
        if (save != null) return save;
    }
    return null;
}

private File getOutputFile(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        return createTemporaryFile(params);
    }
    
    if (params.outfile == null || params.outfile.length() == 0) {
        return showSaveDialog();
    }
    
    return new File(params.outfile);
}

private File createTemporaryFile(ExportParameters params) {
    File tmp = null;
    try {
        String name = removeExtension(imp.getTitle());
        String n = name + ".ome.tif";
        tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        File[] list = p.listFiles();
        
        deleteExistingTempFile(list, n, p);
        
        String outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        
        return new File(outfile);
    } catch (Exception e) {
        // fall back to window mode
        return null;
    } finally {
        if (tmp != null) tmp.delete();
    }
}

private void deleteExistingTempFile(File[] list, String fileName, File parent) {
    if (list != null) {
        File toDelete = null;
        for (int i = 0; i < list.length; i++) {
            if (list[i].getName().equals(fileName)) {
                toDelete = list[i];
                break;
            }
        }
        if (toDelete != null) {
            toDelete.delete();
        }
    }
}

private File showSaveDialog() {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    FileFilter defaultFilter = getDefaultFileFilter(fc);
    if (defaultFilter != null) fc.setFileFilter(defaultFilter);

    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }
    
    File f = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(f);
    
    if (handleExistingFile(fc, f, dir, name)) {
        return null;
    }
    
    if (dir == null || name == null) return null;
    return new File(dir, name);
}

private FileFilter getDefaultFileFilter(JFileChooser fc) {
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
    return defaultFilter;
}

private boolean handleExistingFile(JFileChooser fc, File f, String dir, String name) {
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret != JOptionPane.OK_OPTION;
    } else {
        return handleFileFilterExtension(fc, f, dir, name);
    }
}

private boolean handleFileFilterExtension(JFileChooser fc, File f, String dir, String name) {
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

        f = fc.getSelectedFile();
        String filePath = f.getAbsolutePath();
        if (!filePath.endsWith("." + ext[0])) {
            f = new File(filePath + '.' + ext[0]);
        }
        if (f.exists()) {
            int ret1 = JOptionPane.showConfirmDialog(fc,
                    "The file " + f.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret1 != JOptionPane.OK_OPTION) return true;
        }
    }
    return false;
}

private ExportConfiguration getExportConfiguration(ExportParameters params) {
    if (params.windowless) {
        setDefaultValuesForWindowless(params);
    }
    
    if (shouldPromptForMultipleFiles(params)) {
        if (!promptForMultipleFiles(params)) {
            return null;
        }
    }
    
    return new ExportConfiguration(params);
}

private void setDefaultValuesForWindowless(ExportParameters params) {
    if (params.splitZ == null) params.splitZ = Boolean.FALSE;
    if (params.splitC == null) params.splitC = Boolean.FALSE;
    if (params.splitT == null) params.splitT = Boolean.FALSE;
    if (params.padded == null) params.padded = Boolean.FALSE;
    if (params.noLookupTables == null) params.noLookupTables = false;
}

private boolean shouldPromptForMultipleFiles(ExportParameters params) {
    return params.splitZ == null || params.splitC == null || params.splitT == null;
}

private boolean promptForMultipleFiles(ExportParameters params) {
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

private void performExport(File outputFile, ExportConfiguration config) {
    try (IFormatWriter w = new ImageWriter().getWriter(outputFile.getAbsolutePath())) {
        MetadataAndImageInfo info = prepareMetadata(w);
        if (info == null) return;
        
        String[] outputFiles = generateOutputFiles(outputFile.getAbsolutePath(), config, info.store);
        
        if (!validateOutputFiles(outputFiles, config.windowless)) {
            return;
        }
        
        writeImage(w, outputFiles, config, info);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private MetadataAndImageInfo prepareMetadata(IFormatWriter w) throws Exception {
    MetadataAndImageInfo info = new MetadataAndImageInfo();
    
    info.ptype = getImagePixelType();
    info.channels = (info.ptype == FormatTools.UINT8 && imp.getType() == ImagePlus.COLOR_RGB) ? 3 : 1;
    
    FileInfo fi = imp.getOriginalFileInfo();
    info.xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;

    info.store = createMetadataStore(info.xml);
    if (info.store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
    
    updateMetadata(info.store, info.ptype, info.channels);
    
    return info;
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

private IMetadata createMetadataStore(String xml) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        return service.createOMEXMLMetadata(xml);
    } catch (Exception e) {
        return null;
    }
}

private void updateMetadata(IMetadata store, int ptype, int channels) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    cleanupROIList(root, store);
    
    if (store.getImageCount() > 1) {
        adjustForMultipleSeries(store, ptype);
    }
    
    setBasicImageProperties(store, ptype, channels);
    setPhysicalSizes(store);
    handleStackSizeMismatch(store);
}

private void cleanupROIList(OMEXMLMetadataRoot root, IMetadata store) {
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
}

private void setBasicImageProperties(IMetadata store, int ptype, int channels) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
    
    if (store.getImageID(0) == null) {
        store.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (store.getPixelsID(0) == null) {
        store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private void setPhysicalSizes(IMetadata store) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private String[] generateOutputFiles(String outfile, ExportConfiguration config, IMetadata store) {
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    if (config.splitZ || config.splitC || config.splitT) {
        return generateSplitOutputFiles(outfile, config, sizeZ, sizeC, sizeT, store);
    }
    
    return new String[]{outfile};
}

private String[] generateSplitOutputFiles(String outfile, ExportConfiguration config, 
        int sizeZ, int sizeC, int sizeT, IMetadata store) {
    int nFiles = calculateNumberOfFiles(config, sizeZ, sizeC, sizeT);
    String[] outputFiles = new String[nFiles];

    int dot = outfile.indexOf(".", outfile.lastIndexOf(File.separator));
    String base = outfile.substring(0, dot);
    String ext = outfile.substring(dot);

    int nextFile = 0;
    for (int t = 0; t < (config.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (config.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (config.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT, z, c, t);
                String pattern = base + (config.splitZ ? "_Z%z" : "") + (config.splitC ? "_C%c" : "") + (config.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, config.padded);
            }
        }
    }
    
    return outputFiles;
}

private int calculateNumberOfFiles(ExportConfiguration config, int sizeZ, int sizeC, int sizeT) {
    int nFiles = 1;
    if (config.splitZ) nFiles *= sizeZ;
    if (config.splitC) nFiles *= sizeC;
    if (config.splitT) nFiles *= sizeT;
    return nFiles;
}

private boolean validateOutputFiles(String[] outputFiles, boolean windowless) {
    boolean filesExist = checkIfFilesExist(outputFiles);
    if (filesExist && !windowless) {
        return confirmFileReplacement(outputFiles);
    } else if (filesExist) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }
    return true;
}

private boolean checkIfFilesExist(String[] outputFiles) {
    for (int i = 0; i < outputFiles.length; i++) {
        if (new File(outputFiles[i]).exists()) {
            return true;
        }
    }
    return false;
}

private boolean confirmFileReplacement(String[] outputFiles) {
    int ret1 = JOptionPane.showConfirmDialog(null,
            "Some files already exist. \n" +
                    "Would you like to replace them?", "Replace?",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
    if (ret1 != JOptionPane.OK_OPTION) {
        return false;
    }
    
    for (int i = 0; i < outputFiles.length; i++) {
        new File(outputFiles[i]).delete();
    }
    return true;
}

private void writeImage(IFormatWriter w, String[] outputFiles, ExportConfiguration config, MetadataAndImageInfo info) throws Exception {
    setupWriter(w, config, info.store, outputFiles[0]);
    
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = w.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;

    boolean littleEndian = getLittleEndianFlag(info.store);
    byte[] plane = null;
    w.setInterleaved(false);

    int[] no = new int[outputFiles.length];
    int sizeZ = info.store.getPixelsSizeZ(0).getValue();
    int sizeC = info.store.getPixelsSizeC(0).getValue();
    int sizeT = info.store.getPixelsSizeT(0).getValue();
    
    LUT[] luts = getLUTs();
    
    for (int i = start; i < end; i++) {
        updateProgress(doStack, i, size);
        
        ImageProcessor proc = is.getProcessor(i + 1);
        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }

        plane = processImagePlane(proc, littleEndian, info.ptype);
        
        int fileIndex = getFileIndex(doStack, i, sizeZ, sizeC, sizeT, config, size);
        
        if (!w.isSupportedType(info.ptype)) {
            IJ.error("Pixel type not supported by this format.");
        } else {
            w.changeOutputFile(outputFiles[fileIndex]);
            savePlaneWithColorModel(w, proc, fileIndex, no, plane, luts, littleEndian, info.ptype, config.noLookupTables);
        }
    }
    w.close();
}

private void setupWriter(IFormatWriter w, ExportConfiguration config, IMetadata store, String firstOutputFile) throws Exception {
    w.setWriteSequentially(true);
    if (firstOutputFile != null) new File(firstOutputFile).delete();
    if (config.compression != null) {
        w.setCompression(config.compression);
    }
    if (config.saveRoi != null && config.saveRoi.booleanValue()) {
        ROIHandler.saveROIs(store);
    }
    w.setMetadataRetrieve(store);
}

private boolean getLittleEndianFlag(IMetadata store) {
    if (store.getPixelsBigEndian(0) != null) {
        return !store.getPixelsBigEndian(0).booleanValue();
    } else if (store.getPixelsBinDataCount(0) == 0) {
        return !store.getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return false;
}

private byte[] processImagePlane(ImageProcessor proc, boolean littleEndian, int pixelType) {
    int x = proc.getWidth();
    int y = proc.getHeight();

    if (proc instanceof ByteProcessor) {
        return (byte[]) proc.getPixels();
    } else if (proc instanceof ShortProcessor) {
        return DataTools.shortsToBytes((short[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        byte[][] pix = new byte[3][x * y];
        ((ColorProcessor) proc).getRGB(pix[0], pix[1], pix[2]);
        byte[] plane = new byte[3 * x * y];
        System.arraycopy(pix[0], 0, plane, 0, x * y);
        System.arraycopy(pix[1], 0, plane, x * y, x * y);
        System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);
        return plane;
    }
    return null;
}

private void updateProgress(boolean doStack, int currentIndex, int totalSize) {
    if (doStack) {
        BF.status(false, "Saving plane " + (currentIndex + 1) + "/" + totalSize);
        BF.progress(false, currentIndex, totalSize);
    } else {
        BF.status(false, "Saving image");
    }
}

private int getFileIndex(boolean doStack, int planeIndex, int sizeZ, int sizeC, int sizeT, 
        ExportConfiguration config, int totalSize) {
    if (!doStack) return 0;
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, totalSize, planeIndex);
    int realZ = config.splitZ ? sizeZ : 1;
    int realC = config.splitC ? sizeC : 1;
    int realT = config.splitT ? sizeT : 1;

    if (!config.splitZ) {
        coords[0] = 0;
        realZ = 1;
    }
    if (!config.splitC) {
        coords[1] = 0;
        realC = 1;
    }
    if (!config.splitT) {
        coords[2] = 0;
        realT = 1;
    }
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, coords[0], coords[1], coords[2]);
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

private void savePlaneWithColorModel(IFormatWriter w, ImageProcessor proc, int fileIndex, 
        int[] no, byte[] plane, LUT[] luts, boolean littleEndian, int pixelType, boolean noLookupTables) 
        throws Exception {
    
    int currentChannel = getCurrentChannel(fileIndex, no.length);
    
    if (!proc.isDefaultLut() && !noLookupTables) {
        if (luts[currentChannel] != null) {
            applyLUTToWriter(w, luts[currentChannel], pixelType, littleEndian);
        } else {
            w.setColorModel(proc.getColorModel());
        }
    }
    w.saveBytes(no[fileIndex]++, plane);
}

private int getCurrentChannel(int fileIndex, int numFiles) {
    return fileIndex % Math.max(1, numFiles);
}

private void applyLUTToWriter(IFormatWriter w, LUT lut, int pixelType, boolean littleEndian) throws Exception {
    int bpp = FormatTools.getBytesPerPixel(pixelType);
    if (bpp == 1) {
        w.setColorModel(lut);
    } else if (bpp == 2) {
        apply16BitLUT(w, lut, littleEndian);
    }
}

private void apply16BitLUT(IFormatWriter w, LUT lut, boolean littleEndian) throws Exception {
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

private void adjustForMultipleSeries(IMetadata store, int ptype) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(store, ptype);
    
    int series = selectBestSeries(matchingSeries);
    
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
    ArrayList<Integer> matchingSeries = new ArrayList<Integer>();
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

private int selectBestSeries(ArrayList<Integer> matchingSeries) {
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

private void handleStackSizeMismatch(IMetadata store) {
    if (imp.getImageStackSize() != imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

// Helper classes to encapsulate data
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

private static class ExportConfiguration {
    Boolean splitZ;
    Boolean splitC;
    Boolean splitT;
    Boolean padded;
    Boolean saveRoi;
    String compression;
    Boolean noLookupTables;
    boolean windowless;
    
    ExportConfiguration(ExportParameters params) {
        this.splitZ = params.splitZ;
        this.splitC = params.splitC;
        this.splitT = params.splitT;
        this.padded = params.padded;
        this.saveRoi = params.saveRoi;
        this.compression = params.compression;
        this.noLookupTables = params.noLookupTables;
        this.windowless = params.windowless;
    }
}

private static class MetadataAndImageInfo {
    int ptype;
    int channels;
    String xml;
    IMetadata store;
}