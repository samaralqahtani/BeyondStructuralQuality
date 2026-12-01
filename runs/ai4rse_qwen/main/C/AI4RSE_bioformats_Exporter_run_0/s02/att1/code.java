public void run() {
    ExportParameters params = parseMacroArguments();
    params = handleWindowlessMode(params);
    params = getOutputFile(params);
    params = getSplitOptions(params);
    
    try {
        processAndExportImage(params);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private ExportParameters parseMacroArguments() {
    ExportParameters params = new ExportParameters();
    
    if (plugin.arg != null) {
        params.outfile = Macro.getValue(plugin.arg, "outfile", null);
        params.compression = Macro.getValue(plugin.arg, "compression", null);
        
        // Parse boolean parameters
        String z = Macro.getValue(plugin.arg, "splitZ", null);
        String c = Macro.getValue(plugin.arg, "splitC", null);
        String t = Macro.getValue(plugin.arg, "splitT", null);
        String zeroPad = Macro.getValue(plugin.arg, "padded", null);
        String sr = Macro.getValue(plugin.arg, "saveRoi", null);
        
        params.splitZ = z == null ? null : Boolean.valueOf(z);
        params.splitC = c == null ? null : Boolean.valueOf(c);
        params.splitT = t == null ? null : Boolean.valueOf(t);
        params.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
        params.saveRoi = sr == null ? null : Boolean.valueOf(sr);
        
        // Handle image ID
        String id = Macro.getValue(plugin.arg, "imageid", null);
        if (id != null) {
            try {
                int imageID = Integer.parseInt(id);
                ImagePlus plus = WindowManager.getImage(imageID);
                if (plus != null) imp = plus;
            } catch (Exception e) {
                // Use current imagePlus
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

private ExportParameters handleWindowlessMode(ExportParameters params) {
    if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
        try {
            String name = removeExtension(imp.getTitle());
            String n = name + ".ome.tif";
            File tmp = File.createTempFile(name, ".ome.tif");
            File p = tmp.getParentFile();
            File[] list = p.listFiles();
            
            // Delete previous tmp file with same name if any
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
            
            params.outfile = new File(p, n).getAbsolutePath();
            if (Recorder.record) Recorder.recordPath("outputfile", params.outfile);
            IJ.log("exporter outputfile " + params.outfile);
        } catch (Exception e) {
            // Fall back to window mode
        }
    }
    
    return params;
}

private ExportParameters getOutputFile(ExportParameters params) {
    if (params.outfile == null || params.outfile.length() == 0) {
        FileSelectionResult result = showSaveDialog();
        if (result == null) {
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

    // Set OME-TIFF as the default output format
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

    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        return null;
    }
    
    File f = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(f);
    
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) f = null;
    } else {
        // Ensure filename matches selected filter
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
                // Append chosen extension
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
                if (ret1 != JOptionPane.OK_OPTION) f = null;
            }
        }
    }
    
    if (f == null) return null;
    
    // Do some ImageJ bookkeeping
    OpenDialog.setDefaultDirectory(dir);
    if (Recorder.record) Recorder.recordPath("save", dir + name);

    if (dir == null || name == null) return null;
    String filePath = new File(dir, name).getAbsolutePath();
    if (filePath == null) return null;
    
    return new FileSelectionResult(filePath, f);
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
        // Ask if we want to export multiple files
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

        params.splitZ = multiFile.getNextBoolean();
        params.splitT = multiFile.getNextBoolean();
        params.splitC = multiFile.getNextBoolean();
        params.padded = multiFile.getNextBoolean();
        params.noLookupTables = multiFile.getNextBoolean();
        
        if (multiFile.wasCanceled()) {
            Macro.abort();
        }
    }
    
    return params;
}

private void processAndExportImage(ExportParameters params) throws FormatException, IOException {
    try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
        ImageProcessingContext context = createImageProcessingContext();
        IMetadata store = prepareMetadata(context);
        
        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return;
        }
        
        cleanupMetadata(store);
        setupImageDimensions(store, context);
        setupCalibration(store, context);
        
        String[] outputFiles = generateOutputFiles(params, store);
        validateOutputFiles(params, outputFiles);
        
        writeImage(params, w, store, outputFiles, context);
    }
}

private ImageProcessingContext createImageProcessingContext() {
    ImageProcessingContext context = new ImageProcessingContext();
    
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
    
    return context;
}

private IMetadata prepareMetadata(ImageProcessingContext context) {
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
    
    return store;
}

private void cleanupMetadata(IMetadata store) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    if (root.sizeOfROIList() > 0) {
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
}

private void setupImageDimensions(IMetadata store, ImageProcessingContext context) {
    if (store.getImageID(0) == null) {
        store.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (store.getPixelsID(0) == null) {
        store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }
    
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(context.channels * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void setupCalibration(IMetadata store, ImageProcessingContext context) {
    Calibration cal = imp.getCalibration();
    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);
}

private String[] generateOutputFiles(ExportParameters params, IMetadata store) {
    String[] outputFiles = new String[]{params.outfile};
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (params.splitZ || params.splitC || params.splitT) {
        int nFiles = 1;
        if (params.splitZ) nFiles *= sizeZ;
        if (params.splitC) nFiles *= sizeC;
        if (params.splitT) nFiles *= sizeT;

        outputFiles = new String[nFiles];

        int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
        String base = params.outfile.substring(0, dot);
        String ext = params.outfile.substring(dot);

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
    
    return outputFiles;
}

private void validateOutputFiles(ExportParameters params, String[] outputFiles) {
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
    
    if (in && !params.windowless) {
        int ret1 = JOptionPane.showConfirmDialog(null,
                "Some files already exist. \n" +
                        "Would you like to replace them?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret1 != JOptionPane.OK_OPTION) {
            Macro.abort();
        }
        // Delete the files overwrite does not correctly work
        for (int i = 0; i < outputFiles.length; i++) {
            new File(outputFiles[i]).delete();
        }
    } else if (in) {
        IJ.error("Some files already exist; delete them and try again.");
        Macro.abort();
    }
}

private void writeImage(ExportParameters params, IFormatWriter w, IMetadata store, 
                       String[] outputFiles, ImageProcessingContext context) throws FormatException, IOException {
    // We are now ready to write the image
    if (params.selectedFile != null) params.selectedFile.delete(); // delete the file.
    
    if (params.compression != null) {
        w.setCompression(params.compression);
    }
    
    // Save ROI's
    if (params.saveRoi != null && params.saveRoi.booleanValue()) {
        ROIHandler.saveROIs(store);
    }
    
    w.setMetadataRetrieve(store);
    
    // Convert and save slices
    int size = imp.getImageStackSize();
    ImageStack is = imp.getImageStack();
    boolean doStack = w.canDoStacks() && size > 1;
    int start = doStack ? 0 : imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;

    boolean littleEndian = getLittleEndianFlag(w);
    byte[] plane = null;
    w.setInterleaved(false);

    int[] no = new int[outputFiles.length];
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();
    
    for (int i = start; i < end; i++) {
        if (doStack) {
            BF.status(false, "Saving plane " + (i + 1) + "/" + size);
            BF.progress(false, i, size);
        } else {
            BF.status(false, "Saving image");
        }
        
        ImageProcessor proc = is.getProcessor(i + 1);
        plane = processImagePlane(proc, littleEndian, context.applyCalibrationFunction);
        
        int fileIndex = getFileIndex(doStack, i, sizeZ, sizeC, sizeT, params, context);
        
        if (!w.isSupportedType(getPixelType(proc))) {
            IJ.error("Pixel type not supported by this format.");
        } else {
            w.changeOutputFile(outputFiles[fileIndex]);
            saveWithColorModel(w, proc, plane, no, fileIndex, context, littleEndian, params);
        }
    }
    w.close();
}

private boolean getLittleEndianFlag(IFormatWriter w) {
    boolean littleEndian = false;
    if (w.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        littleEndian = !w.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    } else if (w.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        littleEndian = !w.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    return littleEndian;
}

private byte[] processImagePlane(ImageProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
    if (proc instanceof ByteProcessor) {
        if (applyCalibrationFunction) {
            // Don't alter 'pixels' directly as that will affect the open ImagePlus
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
    } else if (proc instanceof ShortProcessor) {
        return processShortProcessor((ShortProcessor) proc, littleEndian, applyCalibrationFunction);
    } else if (proc instanceof FloatProcessor) {
        return DataTools.floatsToBytes((float[]) proc.getPixels(), littleEndian);
    } else if (proc instanceof ColorProcessor) {
        return processColorProcessor((ColorProcessor) proc);
    }
    return null;
}

private byte[] processShortProcessor(ShortProcessor proc, boolean littleEndian, boolean applyCalibrationFunction) {
    short[] pixels = (short[]) proc.getPixels();
    if (applyCalibrationFunction) {
        // Don't alter 'pixels' directly as that will affect the open ImagePlus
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

private byte[] processColorProcessor(ColorProcessor proc) {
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
                        ExportParameters params, ImageProcessingContext context) {
    if (!doStack) return 0;
    
    int[] coords = FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, 
                                           imp.getStackSize(), planeIndex);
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
    
    return FormatTools.getIndex(ORDER, realZ, realC, realT,
                               realZ * realC * realT, coords[0], coords[1], coords[2]);
}

private int getPixelType(ImageProcessor proc) {
    if (proc instanceof ColorProcessor) {
        return FormatTools.UINT8;
    } else if (proc instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }
    Image firstImage = proc.createImage();
    firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
    return AWTImageTools.getPixelType((BufferedImage) firstImage);
}

private void saveWithColorModel(IFormatWriter w, ImageProcessor proc, byte[] plane, 
                               int[] no, int fileIndex, ImageProcessingContext context, 
                               boolean littleEndian, ExportParameters params) throws FormatException, IOException {
    int currentChannel = FormatTools.getZCTCoords(
            ORDER, context.sizeZ, context.sizeC, context.sizeT, imp.getStackSize(), 
            imp.getCurrentSlice() - 1)[1];

    // Only save the lookup table if it is not the default grayscale LUT
    if (!proc.isDefaultLut() && (params.noLookupTables == null || !params.noLookupTables)) {
        LUT[] luts = new LUT[imp.getNChannels()];
        if (imp instanceof CompositeImage) {
            luts[currentChannel] = ((CompositeImage) imp).getChannelLut(currentChannel + 1);
        }
        
        if (luts[currentChannel] != null) {
            applyColorModel(w, luts[currentChannel], context.ptype, littleEndian);
        } else {
            w.setColorModel(proc.getColorModel());
        }
    }
    w.saveBytes(no[fileIndex]++, plane);
}

private void applyColorModel(IFormatWriter w, LUT lut, int pixelType, boolean littleEndian) throws FormatException {
    // Expand to 16-bit LUT if necessary
    int bpp = FormatTools.getBytesPerPixel(pixelType);
    if (bpp == 1) {
        w.setColorModel(lut);
    } else if (bpp == 2) {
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
    File selectedFile = null;
}

private static class FileSelectionResult {
    String filePath;
    File selectedFile;
    
    FileSelectionResult(String filePath, File selectedFile) {
        this.filePath = filePath;
        this.selectedFile = selectedFile;
    }
}

private static class ImageProcessingContext {
    int ptype = 0;
    int channels = 1;
    int sizeZ = 0;
    int sizeC = 0;
    int sizeT = 0;
    boolean applyCalibrationFunction = false;
}