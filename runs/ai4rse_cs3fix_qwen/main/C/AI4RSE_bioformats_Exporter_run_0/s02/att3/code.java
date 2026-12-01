public void run() {
    ExportParameters params = parseMacroArguments();
    params = handleWindowlessMode(params);
    params = getOutputFile(params);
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
        params.outfile = createTempOutputFile();
    }
    return params;
}

private String createTempOutputFile() {
    try {
        String name = removeExtension(imp.getTitle());
        String fileName = name + ".ome.tif";
        File tmp = File.createTempFile(name, ".ome.tif");
        File parent = tmp.getParentFile();
        
        // Delete previous tmp file with same name if exists
        File[] list = parent.listFiles();
        if (list != null) {
            for (File file : list) {
                if (file.getName().equals(fileName)) {
                    file.delete();
                    break;
                }
            }
        }
        
        String outfile = new File(parent, fileName).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", outfile);
        IJ.log("exporter outputfile " + outfile);
        
        tmp.delete();
        return outfile;
    } catch (Exception e) {
        // fall back to window mode
        return null;
    }
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile == null || params.outfile.length() == 0) {
        FileSelectionResult result = showSaveDialog();
        if (result == null) {
            Macro.abort();
            return params;
        }
        
        params.outfile = result.selectedFile.getAbsolutePath();
        params.outputFile = result.selectedFile;
        
        if (Recorder.record) {
            Recorder.recordPath("save", result.directory + result.fileName);
        }
    } else {
        params.outputFile = new File(params.outfile);
    }
    
    return params;
}

private FileSelectionResult showSaveDialog() {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    // Set OME-TIFF as the default output format
    setDefaultFileFilter(fc);

    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        return null;
    }
    
    File selectedFile = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(selectedFile);
    
    if (selectedFile.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + selectedFile.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) selectedFile = null;
    } else {
        selectedFile = ensureCorrectExtension(fc, selectedFile, name);
        name = fc.getName(selectedFile);
        
        if (selectedFile.exists()) {
            int ret = JOptionPane.showConfirmDialog(fc,
                    "The file " + selectedFile.getName() + " already exists. \n" +
                            "Would you like to replace it?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret != JOptionPane.OK_OPTION) selectedFile = null;
        }
    }
    
    if (selectedFile == null) return null;
    
    OpenDialog.setDefaultDirectory(dir);
    return new FileSelectionResult(selectedFile, dir, name);
}

private void setDefaultFileFilter(JFileChooser fc) {
    FileFilter[] ff = fc.getChoosableFileFilters();
    FileFilter defaultFilter = null;
    for (int i=0; i<ff.length; i++) {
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

private File ensureCorrectExtension(JFileChooser fc, File selectedFile, String name) {
    FileFilter filter = fc.getFileFilter();
    if (filter instanceof ExtensionFileFilter) {
        ExtensionFileFilter eff = (ExtensionFileFilter) filter;
        String[] ext = eff.getExtensions();
        String lName = name.toLowerCase();
        boolean hasExtension = false;
        for (int i=0; i<ext.length; i++) {
            if (lName.endsWith("." + ext[i])) {
                hasExtension = true;
                break;
            }
        }
        if (!hasExtension && ext.length > 0) {
            String filePath = selectedFile.getAbsolutePath();
            return new File(filePath + '.' + ext[0]);
        }
    }
    return selectedFile;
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

    // only allow LUTs to be turned off via macro for now
    Vector checkboxes = multiFile.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
    multiFile.showDialog();

    params.splitZ = multiFile.getNextBoolean();
    params.splitT = multiFile.getNextBoolean();
    params.splitC = multiFile.getNextBoolean();
    params.padded = multiFile.getNextBoolean();
    params.noLookupTables = multiFile.getNextBoolean();
    
    if (multiFile.wasCanceled()) {
        Macro.abort();
    }
    
    return params;
}

private void processAndExportImage(ExportParameters params) {
    try (IFormatWriter writer = new ImageWriter().getWriter(params.outfile)) {
        ImageProcessingContext context = prepareImageProcessingContext(writer);
        IMetadata store = prepareMetadata(context);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        cleanupROI(store);
        updateMetadataForExport(store, context);
        String[] outputFiles = prepareOutputFiles(params, store);
        
        if (validatePixelType(writer, context.thisType)) return;
        params.compression = getCompressionType(writer, params.compression, params.windowless);
        
        if (!handleExistingFiles(outputFiles, params.windowless)) return;
        
        params.outputFile.delete(); // delete the file
        saveROIs(store, params.saveRoi);
        exportImagePlanes(writer, store, outputFiles, params.noLookupTables);
        
    } catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}

private ImageProcessingContext prepareImageProcessingContext(IFormatWriter writer) {
    ImageProcessingContext context = new ImageProcessingContext();
    context.ptype = getPixelType(imp.getType());
    context.channels = imp.getType() == ImagePlus.COLOR_RGB ? 3 : 1;
    context.title = imp.getTitle();
    
    writer.setWriteSequentially(true);
    FileInfo fi = imp.getOriginalFileInfo();
    context.xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;
        
    return context;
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

private IMetadata prepareMetadata(ImageProcessingContext context) {
    OMEXMLService service = null;
    IMetadata store = null;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(context.xml);
    } catch (DependencyException | ServiceException e) {
        // Handle exceptions silently
    }
    
    return store;
}

private void cleanupROI(IMetadata store) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
}

private void updateMetadataForExport(IMetadata store, ImageProcessingContext context) {
    if (context.xml == null) {
        store.createRoot();
    } else {
        updateMultipleSeriesMetadata(store, context);
    }
    
    updateImageDimensions(store, context);
    updatePixelType(store, context.ptype);
    updateChannelInformation(store, context.channels);
    updateCalibrationInformation(store);
    updateOriginalMetadata(store);
}

private void updateMultipleSeriesMetadata(IMetadata store, ImageProcessingContext context) {
    if (store.getImageCount() > 1) {
        OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
        ArrayList<Integer> matchingSeries = findMatchingSeries(store, context.ptype, context.title);
        int series = selectBestSeries(matchingSeries);
        
        ome.xml.model.Image exportImage = root.getImage(series);
        List<ome.xml.model.Image> allImages = root.copyImageList();
        for (ome.xml.model.Image img : allImages) {
            if (!img.equals(exportImage)) {
                root.removeImage(img);
            }
        }
        store.setRoot(root);
    }
}

private ArrayList<Integer> findMatchingSeries(IMetadata store, int ptype, String title) {
    ArrayList<Integer> matchingSeries = new ArrayList<Integer>();
    for (int series=0; series<store.getImageCount(); series++) {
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
        for (int i=0; i<matchingSeries.size(); i++) {
            int index = matchingSeries.get(i);
            String name = store.getImageName(index);
            boolean valid = true;
            for (int j=0; j<matchingSeries.size(); j++) {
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

private void updateImageDimensions(IMetadata store, ImageProcessingContext context) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(context.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
    
    if (imp.getImageStackSize() != imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) {
        store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private void updatePixelType(IMetadata store, int ptype) {
    boolean applyCalibrationFunction = false;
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
          FormatTools.getBytesPerPixel(ptype)))
        {
          store.setPixelsType(PixelType.fromString(
            FormatTools.getPixelTypeString(ptype)), 0);
        }
        else if (FormatTools.isSigned(originalType)) {
          applyCalibrationFunction = true;
        }
    }
    catch (EnumerationException e) { }
    
    if (store.getPixelsBinDataCount(0) == 0 ||
            store.getPixelsBinDataBigEndian(0, 0) == null)
    {
        store.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
    }
    if (store.getPixelsDimensionOrder(0) == null) {
        try {
            store.setPixelsDimensionOrder(DimensionOrder.fromString(ORDER), 0);
        }
        catch (EnumerationException e) { }
    }
}

private void updateChannelInformation(IMetadata store, int channels) {
    LUT[] luts = new LUT[imp.getNChannels()];
    for (int c=0; c<imp.getNChannels(); c++) {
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

private void updateCalibrationInformation(IMetadata store) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private void updateOriginalMetadata(IMetadata store) {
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
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service = factory.getInstance(OMEXMLService.class);
        service.populateOriginalMetadata(service.getOMEMetadata(store), originalMetadata);
    } catch (ServiceException | DependencyException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private String[] prepareOutputFiles(ExportParameters params, IMetadata store) {
    String[] outputFiles = new String[] {params.outfile};
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (params.splitZ || params.splitC || params.splitT) {
        outputFiles = generateSplitFileNames(params, sizeZ, sizeC, sizeT);
    }

    adjustMetadataForNonOMEFormat(params, store, sizeZ, sizeC, sizeT);
    return outputFiles;
}

private String[] generateSplitFileNames(ExportParameters params, int sizeZ, int sizeC, int sizeT) {
    int nFiles = calculateNumberOfFiles(params, sizeZ, sizeC, sizeT);
    String[] outputFiles = new String[nFiles];

    int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
    String base = params.outfile.substring(0, dot);
    String ext = params.outfile.substring(dot);

    int nextFile = 0;
    for (int t=0; t<(params.splitT ? sizeT : 1); t++) {
        for (int z=0; z<(params.splitZ ? sizeZ : 1); z++) {
            for (int c=0; c<(params.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ*sizeC*sizeT, z, c, t);
                String pattern = base + (params.splitZ ? "_Z%z" : "") + (params.splitC ? "_C%c" : "") + (params.splitT ? "_T%t" : "") + ext;
                outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, params.padded);
            }
        }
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

private void adjustMetadataForNonOMEFormat(ExportParameters params, IMetadata store, int sizeZ, int sizeC, int sizeT) {
    try {
        IFormatWriter writer = new ImageWriter().getWriter(params.outfile);
        if (!writer.getFormat().startsWith("OME")) {
            if (params.splitZ) store.setPixelsSizeZ(new PositiveInteger(1), 0);
            if (params.splitC) store.setPixelsSizeC(new PositiveInteger(1), 0);
            if (params.splitT) store.setPixelsSizeT(new PositiveInteger(1), 0);
        }
    } catch (FormatException e) {
        // Ignore format exception
    }
}

private boolean validatePixelType(IFormatWriter writer, int thisType) {
    boolean notSupportedType = !writer.isSupportedType(thisType);
    if (notSupportedType) {
        IJ.error("Pixel type (" + FormatTools.getPixelTypeString(thisType) +
                ") not supported by this format.");
    }
    return notSupportedType;
}

private String getCompressionType(IFormatWriter writer, String compression, boolean windowless) {
    String[] codecs = writer.getCompressionTypes();
    if (codecs != null && codecs.length > 1) {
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
            gd.addCheckbox("Export ROIs", true);
            gd.showDialog();
            
            if (gd.wasCanceled()) return null;
            return gd.getNextChoice();
        }
    }
    return compression;
}

private boolean handleExistingFiles(String[] outputFiles, boolean windowless) {
    boolean filesExist = checkForExistingFiles(outputFiles);
    if (filesExist) {
        if (!windowless) {
            int ret = JOptionPane.showConfirmDialog(null,
                    "Some files already exist. \n" +
                            "Would you like to replace them?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret != JOptionPane.OK_OPTION) {
                return false;
            }
            //Delete the files overwrite does not correctly work
            for (String outputFile : outputFiles) {
                new File(outputFile).delete();
            }
        } else {
            IJ.error("Some files already exist; delete them and try again.");
            return false;
        }
    }
    return true;
}

private boolean checkForExistingFiles(String[] outputFiles) {
    if (outputFiles.length > 1) {
        for (String outputFile : outputFiles) {
            if (new File(outputFile).exists()) {
                return true;
            }
        }
    }
    return false;
}

private void saveROIs(IMetadata store, Boolean saveRoi) {
    if (saveRoi != null && saveRoi.booleanValue()) {
        ROIHandler.saveROIs(store);
    }
}

private void exportImagePlanes(IFormatWriter writer, IMetadata store, String[] outputFiles, Boolean noLookupTables) {
    writer.setMetadataRetrieve(store);
    
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;

    boolean littleEndian = getEndianness(writer);
    int[] no = new int[outputFiles.length];
    
    for (int i=start; i<end; i++) {
        exportSinglePlane(writer, store, outputFiles, noLookupTables, 
                         is, doStack, i, start, end, littleEndian, no);
    }
    writer.close();
}

private boolean getEndianness(IFormatWriter writer) {
    boolean littleEndian = false;
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        littleEndian = !writer.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        littleEndian = !writer.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return littleEndian;
}

private void exportSinglePlane(IFormatWriter writer, IMetadata store, 
                               String[] outputFiles, Boolean noLookupTables,
                               ImageStack is, boolean doStack, int i, int start, int end,
                               boolean littleEndian, int[] no) {
    if (doStack) {
        BF.status(false, "Saving plane " + (i + 1) + "/" + (end - start));
        BF.progress(false, i, end - start);
    } else {
        BF.status(false, "Saving image");
    }
    
    ImageProcessor proc = is.getProcessor(i + 1);
    if (proc instanceof RecordedImageProcessor) {
        proc = ((RecordedImageProcessor) proc).getChild();
    }

    byte[] plane = convertPlaneToBytes(proc, littleEndian);
    int fileIndex = getFileIndex(doStack, i, store, outputFiles.length);
    
    writer.changeOutputFile(outputFiles[fileIndex]);
    saveLookupTable(writer, proc, noLookupTables, i, littleEndian);
    writer.saveBytes(no[fileIndex]++, plane);
}

private byte[] convertPlaneToBytes(ImageProcessor proc, boolean littleEndian) {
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

private byte[] convertColorProcessorToBytes(ColorProcessor cp) {
    int x = cp.getWidth();
    int y = cp.getHeight();
    byte[][] pix = new byte[3][x*y];
    cp.getRGB(pix[0], pix[1], pix[2]);
    byte[] plane = new byte[3 * x * y];
    System.arraycopy(pix[0], 0, plane, 0, x * y);
    System.arraycopy(pix[1], 0, plane, x * y, x * y);
    System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);
    return plane;
}

private int getFileIndex(boolean doStack, int planeIndex, IMetadata store, int numFiles) {
    if (!doStack || numFiles <= 1) return 0;
    
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, 
                                           sizeZ * sizeC * sizeT, planeIndex);
    return FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, 
                               sizeZ * sizeC * sizeT, coords[0], coords[1], coords[2]);
}

private void saveLookupTable(IFormatWriter writer, ImageProcessor proc, 
                            Boolean noLookupTables, int planeIndex, boolean littleEndian) {
    if (noLookupTables == null || !noLookupTables.booleanValue()) {
        if (!proc.isDefaultLut()) {
            writer.setColorModel(proc.getColorModel());
        }
    }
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
    File outputFile = null;
}

private static class ImageProcessingContext {
    int ptype = 0;
    int channels = 1;
    String title;
    String xml;
    int thisType;
}

private static class FileSelectionResult {
    File selectedFile;
    String directory;
    String fileName;
    
    FileSelectionResult(File selectedFile, String directory, String fileName) {
        this.selectedFile = selectedFile;
        this.directory = directory;
        this.fileName = fileName;
    }
}