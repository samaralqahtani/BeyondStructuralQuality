public void run() {
    ExportParameters params = parseParameters();
    if (params == null) return;

    File outputFile = getOutputFile(params);
    if (outputFile == null) return;

    ExportConfiguration config = getExportConfiguration(params);
    
    try (IFormatWriter writer = new ImageWriter().getWriter(outputFile.getAbsolutePath())) {
        performExport(writer, outputFile, config);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseParameters() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        parseMacroArguments(params);
    }
    
    if (params.outfile == null) {
        params.outfile = Macro.getValue(Macro.getOptions(), "save", null);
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
    plugin.arg = null;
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

private File getOutputFile(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        return createTemporaryFile();
    }
    
    if (params.outfile == null || params.outfile.length() == 0) {
        return showFileDialog();
    }
    
    return new File(params.outfile);
}

private File createTemporaryFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String fileName = name + ".ome.tif";
        File tmp = File.createTempFile(name, ".ome.tif");
        File parent = tmp.getParentFile();
        
        // Delete previous temp file with same name
        File[] list = parent.listFiles();
        if (list != null) {
            for (File file : list) {
                if (file.getName().equals(fileName)) {
                    file.delete();
                    break;
                }
            }
        }
        
        File result = new File(parent, fileName);
        if (Recorder.record) Recorder.recordPath("outputfile", result.getAbsolutePath());
        IJ.log("exporter outputfile " + result.getAbsolutePath());
        
        tmp.delete();
        return result;
    } catch (Exception e) {
        return null; // Fall back to window mode
    }
}

private File showFileDialog() {
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));
    
    // Set OME-TIFF as default output format
    setDefaultFileFilter(fc);
    
    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }
    
    File selectedFile = fc.getSelectedFile();
    String dir = fc.getCurrentDirectory().getPath() + File.separator;
    String name = fc.getName(selectedFile);
    
    if (handleFileExists(selectedFile, fc)) {
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir + name);
        return new File(dir, name);
    }
    
    Macro.abort();
    return null;
}

private void setDefaultFileFilter(JFileChooser fc) {
    FileFilter[] filters = fc.getChoosableFileFilters();
    FileFilter defaultFilter = null;
    for (FileFilter filter : filters) {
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

private boolean handleFileExists(File file, JFileChooser fc) {
    if (file.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + file.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return ret == JOptionPane.OK_OPTION;
    }
    
    return ensureCorrectExtension(file, fc);
}

private boolean ensureCorrectExtension(File file, JFileChooser fc) {
    FileFilter filter = fc.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return true;
    }
    
    ExtensionFileFilter eff = (ExtensionFileFilter) filter;
    String[] exts = eff.getExtensions();
    String fileName = file.getName().toLowerCase();
    
    for (String ext : exts) {
        if (fileName.endsWith("." + ext)) {
            return true;
        }
    }
    
    if (exts.length > 0) {
        String newFileName = file.getAbsolutePath() + "." + exts[0];
        File newFile = new File(newFileName);
        
        if (newFile.exists()) {
            int ret = JOptionPane.showConfirmDialog(fc,
                    "The file " + newFile.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            return ret == JOptionPane.OK_OPTION;
        }
        
        // Rename the file with correct extension
        try {
            return file.renameTo(newFile);
        } catch (Exception e) {
            return false;
        }
    }
    
    return true;
}

private ExportConfiguration getExportConfiguration(ExportParameters params) {
    ExportConfiguration config = new ExportConfiguration();
    
    if (params.windowless) {
        config.splitZ = params.splitZ != null ? params.splitZ : Boolean.FALSE;
        config.splitC = params.splitC != null ? params.splitC : Boolean.FALSE;
        config.splitT = params.splitT != null ? params.splitT : Boolean.FALSE;
        config.padded = params.padded != null ? params.padded : Boolean.FALSE;
        config.noLookupTables = params.noLookupTables != null ? params.noLookupTables : false;
    } else if (params.splitZ == null || params.splitC == null || params.splitT == null) {
        showMultiFileDialog(config);
    } else {
        config.splitZ = params.splitZ;
        config.splitC = params.splitC;
        config.splitT = params.splitT;
        config.padded = params.padded;
        config.noLookupTables = params.noLookupTables;
    }
    
    return config;
}

private void showMultiFileDialog(ExportConfiguration config) {
    GenericDialog multiFile = new GenericDialog("Bio-Formats Exporter - Multiple Files");
    multiFile.addCheckbox("Write_each_Z_section to a separate file", false);
    multiFile.addCheckbox("Write_each_timepoint to a separate file", false);
    multiFile.addCheckbox("Write_each_channel to a separate file", false);
    multiFile.addCheckbox("Use zero padding for filename indexes", false);
    multiFile.addCheckbox("Do_not_save_lookup_tables", false);
    
    // Hide lookup tables checkbox for UI
    Vector<Checkbox> checkboxes = multiFile.getCheckboxes();
    checkboxes.get(checkboxes.size() - 1).setVisible(false);
    multiFile.showDialog();
    
    config.splitZ = multiFile.getNextBoolean();
    config.splitT = multiFile.getNextBoolean();
    config.splitC = multiFile.getNextBoolean();
    config.padded = multiFile.getNextBoolean();
    config.noLookupTables = multiFile.getNextBoolean();
}

private void performExport(IFormatWriter writer, File outputFile, ExportConfiguration config) 
        throws FormatException, IOException {
    ImageMetadata metadata = extractImageMetadata();
    IMetadata store = createMetadataStore(metadata);
    
    if (store == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }
    
    prepareMetadata(store, metadata);
    String[] outputFiles = generateOutputFiles(outputFile.getAbsolutePath(), store, config);
    
    if (!validateOutputFiles(outputFiles, config)) {
        return;
    }
    
    executeExport(writer, store, outputFiles, config);
}

private ImageMetadata extractImageMetadata() {
    ImageMetadata metadata = new ImageMetadata();
    
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            metadata.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            metadata.channels = 3;
            metadata.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            metadata.pixelType = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            metadata.pixelType = FormatTools.FLOAT;
            break;
    }
    
    metadata.title = imp.getTitle();
    FileInfo fi = imp.getOriginalFileInfo();
    metadata.xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;
        
    return metadata;
}

private IMetadata createMetadataStore(ImageMetadata metadata) {
    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        return service.createOMEXMLMetadata(metadata.xml);
    } catch (DependencyException | ServiceException e) {
        return null;
    }
}

private void prepareMetadata(IMetadata store, ImageMetadata metadata) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    clearROIs(root);
    
    if (metadata.xml == null) {
        store.createRoot();
    } else if (store.getImageCount() > 1) {
        adjustMultipleSeries(store, metadata);
    }
    
    updateImageDimensions(store, metadata);
    updateCalibration(store, metadata);
    updatePhysicalSizes(store);
    populateOriginalMetadata(store);
}

private void clearROIs(OMEXMLMetadataRoot root) {
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
}

private void adjustMultipleSeries(IMetadata store, ImageMetadata metadata) {
    ArrayList<Integer> matchingSeries = findMatchingSeries(store, metadata.pixelType, metadata.title);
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

private ArrayList<Integer> findMatchingSeries(IMetadata store, int pixelType, String title) {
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

private void updateImageDimensions(IMetadata store, ImageMetadata metadata) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(metadata.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
    
    // Handle subset data
    if (imp.getImageStackSize() != imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void updateCalibration(IMetadata store, ImageMetadata metadata) {
    try {
        int originalType = -1;
        if (store.getPixelsType(0) != null) {
            originalType = FormatTools.pixelTypeFromString(store.getPixelsType(0).toString());
        }
        
        if (metadata.pixelType != originalType &&
                (store.getPixelsType(0) == null ||
                        !FormatTools.isSigned(originalType) ||
                        FormatTools.getBytesPerPixel(originalType) !=
                                FormatTools.getBytesPerPixel(metadata.pixelType))) {
            store.setPixelsType(PixelType.fromString(
                    FormatTools.getPixelTypeString(metadata.pixelType)), 0);
        }
    } catch (EnumerationException e) {
        // Ignore
    }
}

private void updatePhysicalSizes(IMetadata store) {
    Calibration cal = imp.getCalibration();
    
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void populateOriginalMetadata(IMetadata store) {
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

private String[] generateOutputFiles(String baseFile, IMetadata store, ExportConfiguration config) {
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    if (!config.splitZ && !config.splitC && !config.splitT) {
        return new String[]{baseFile};
    }
    
    int nFiles = 1;
    if (config.splitZ) nFiles *= sizeZ;
    if (config.splitC) nFiles *= sizeC;
    if (config.splitT) nFiles *= sizeT;
    
    String[] outputFiles = new String[nFiles];
    int dot = baseFile.indexOf(".", baseFile.lastIndexOf(File.separator));
    String base = baseFile.substring(0, dot);
    String ext = baseFile.substring(dot);
    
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

private boolean validateOutputFiles(String[] outputFiles, ExportConfiguration config) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            IJ.error(outputFile + " already exists");
            return false;
        }
    }
    return true;
}

private void executeExport(IFormatWriter writer, IMetadata store, String[] outputFiles, ExportConfiguration config) 
        throws FormatException, IOException {
    writer.setMetadataRetrieve(store);
    writer.setWriteSequentially(true);
    
    ImageStack stack = imp.getImageStack();
    int size = stack.getSize();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;
    
    int[] fileIndices = new int[outputFiles.length];
    for (int i = start; i < end; i++) {
        ImageProcessor proc = stack.getProcessor(i + 1);
        byte[] plane = extractPlaneData(proc, writer);
        
        if (plane != null) {
            int fileIndex = getFileIndexForSlice(i, store, config, doStack);
            writer.changeOutputFile(outputFiles[fileIndex]);
            writer.saveBytes(fileIndices[fileIndex]++, plane);
        }
    }
    
    writer.close();
}

private byte[] extractPlaneData(ImageProcessor proc, IFormatWriter writer) {
    if (proc instanceof ByteProcessor) {
        return (byte[]) proc.getPixels();
    } else if (proc instanceof ShortProcessor) {
        return DataTools.shortsToBytes((short[]) proc.getPixels(), false);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), false);
    } else if (proc instanceof ColorProcessor) {
        ColorProcessor colorProc = (ColorProcessor) proc;
        int width = colorProc.getWidth();
        int height = colorProc.getHeight();
        byte[][] rgb = new byte[3][width * height];
        colorProc.getRGB(rgb[0], rgb[1], rgb[2]);
        
        byte[] plane = new byte[3 * width * height];
        System.arraycopy(rgb[0], 0, plane, 0, width * height);
        System.arraycopy(rgb[1], 0, plane, width * height, width * height);
        System.arraycopy(rgb[2], 0, plane, 2 * width * height, width * height);
        return plane;
    }
    return null;
}

private int getFileIndexForSlice(int sliceIndex, IMetadata store, ExportConfiguration config, boolean doStack) {
    if (!doStack) return 0;
    
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    int totalSize = sizeZ * sizeC * sizeT;
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, totalSize, sliceIndex);
    
    int realZ = config.splitZ ? sizeZ : 1;
    int realC = config.splitC ? sizeC : 1;
    int realT = config.splitT ? sizeT : 1;
    
    if (!config.splitZ) coords[0] = 0;
    if (!config.splitC) coords[1] = 0;
    if (!config.splitT) coords[2] = 0;
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT, realZ * realC * realT, 
            coords[0], coords[1], coords[2]);
}

// Helper classes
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
    Boolean noLookupTables;
}

private static class ImageMetadata {
    int pixelType = 0;
    int channels = 1;
    String title;
    String xml;
}