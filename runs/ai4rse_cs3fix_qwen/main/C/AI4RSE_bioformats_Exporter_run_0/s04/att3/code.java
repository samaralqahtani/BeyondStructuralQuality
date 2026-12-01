public void run() {
    ExportContext context = parseArguments();
    validateAndSetDefaults(context);
    File outputFile = getOutputFile(context);
    if (outputFile == null) return;
    
    ExportOptions options = getExportOptions(context);
    if (options == null) return;

    try (IFormatWriter writer = new ImageWriter().getWriter(context.outfile)) {
        ImageMetadata metadata = prepareMetadata(writer, context, options, outputFile);
        if (metadata == null) return;
        
        writeImage(writer, context, options, metadata);
    } catch (FormatException e) {
        WindowTools.reportException(e);
    } catch (IOException e) {
        WindowTools.reportException(e);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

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
    ImagePlus imp;
    LociExporter plugin;
}

private static class ExportOptions {
    boolean splitZ;
    boolean splitC;
    boolean splitT;
    boolean padded;
    boolean noLookupTables;
    String[] outputFiles;
}

private static class ImageMetadata {
    IMetadata store;
    int sizeZ;
    int sizeC;
    int sizeT;
    int ptype;
    LUT[] luts;
    boolean applyCalibrationFunction;
}

private ExportContext parseArguments() {
    ExportContext context = new ExportContext();
    context.imp = this.imp;
    context.plugin = this.plugin;
    
    if (context.plugin.arg != null) {
        parseMacroArguments(context);
    }
    
    if (context.outfile == null) {
        String options = Macro.getOptions();
        if (options != null) {
            String save = Macro.getValue(options, "save", null);
            if (save != null) context.outfile = save;
        }
    }
    
    return context;
}

private void parseMacroArguments(ExportContext context) {
    context.outfile = Macro.getValue(context.plugin.arg, "outfile", null);

    String z = Macro.getValue(context.plugin.arg, "splitZ", null);
    String c = Macro.getValue(context.plugin.arg, "splitC", null);
    String t = Macro.getValue(context.plugin.arg, "splitT", null);
    String zeroPad = Macro.getValue(context.plugin.arg, "padded", null);
    String sr = Macro.getValue(context.plugin.arg, "saveRoi", null);
    context.compression = Macro.getValue(context.plugin.arg, "compression", null);
    String id = Macro.getValue(context.plugin.arg, "imageid", null);
    
    context.splitZ = z == null ? null : Boolean.valueOf(z);
    context.splitC = c == null ? null : Boolean.valueOf(c);
    context.splitT = t == null ? null : Boolean.valueOf(t);
    context.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
    context.saveRoi = sr == null ? null : Boolean.valueOf(sr);
    
    if (id != null) {
        try {
            int imageID = Integer.parseInt(id);
            ImagePlus plus = WindowManager.getImage(imageID);
            if (plus != null) context.imp = plus;
        } catch (Exception e) {
            // nothing to do, we use the current imagePlus
        }
    }
    
    String w = Macro.getValue(context.plugin.arg, "windowless", null);
    if (w != null) {
        context.windowless = Boolean.valueOf(w);
    }
    
    String lut = Macro.getValue(context.plugin.arg, "skip_luts", "false");
    context.noLookupTables = Boolean.valueOf(lut);
    context.plugin.arg = null;
}

private void validateAndSetDefaults(ExportContext context) {
    if (context.windowless && (context.outfile == null || context.outfile.length() == 0)) {
        createTemporaryFile(context);
    }
}

private void createTemporaryFile(ExportContext context) {
    File tmp = null;
    try {
        String name = removeExtension(context.imp.getTitle());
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
        // fall back to window mode.
    } finally {
        if (tmp != null) tmp.delete();
    }
}

private File getOutputFile(ExportContext context) {
    File f = null;
    if (context.outfile == null || context.outfile.length() == 0) {
        f = showSaveDialog(context);
    } else {
        f = new File(context.outfile);
    }
    return f;
}

private File showSaveDialog(ExportContext context) {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    // set OME-TIFF as the default output format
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

    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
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
        // ensure filename matches selected filter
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
                // append chosen extension
                name = name + "." + ext[0];
            }

            f = fc.getSelectedFile();
            String filePath = f.getAbsolutePath();
            if(!filePath.endsWith("." + ext[0])) {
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
    
    if (f == null) Macro.abort();
    else {
        // do some ImageJ bookkeeping
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir+name);
    }

    if (dir == null || name == null) return null;
    context.outfile = new File(dir, name).getAbsolutePath();
    return f;
}

private ExportOptions getExportOptions(ExportContext context) {
    ExportOptions options = new ExportOptions();
    
    if (context.windowless) {
        options.splitZ = context.splitZ != null ? context.splitZ : false;
        options.splitC = context.splitC != null ? context.splitC : false;
        options.splitT = context.splitT != null ? context.splitT : false;
        options.padded = context.padded != null ? context.padded : false;
        options.noLookupTables = context.noLookupTables != null ? context.noLookupTables : false;
    } else if (context.splitZ == null || context.splitC == null || context.splitT == null) {
        ExportOptions dialogOptions = showMultiFileDialog();
        if (dialogOptions == null) {
            return null;
        }
        options = dialogOptions;
    } else {
        options.splitZ = context.splitZ;
        options.splitC = context.splitC;
        options.splitT = context.splitT;
        options.padded = context.padded != null ? context.padded : false;
        options.noLookupTables = context.noLookupTables != null ? context.noLookupTables : false;
    }
    
    return options;
}

private ExportOptions showMultiFileDialog() {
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

    if (multiFile.wasCanceled()) return null;

    ExportOptions options = new ExportOptions();
    options.splitZ = multiFile.getNextBoolean();
    options.splitT = multiFile.getNextBoolean();
    options.splitC = multiFile.getNextBoolean();
    options.padded = multiFile.getNextBoolean();
    options.noLookupTables = multiFile.getNextBoolean();
    
    return options;
}

private ImageMetadata prepareMetadata(IFormatWriter writer, ExportContext context, ExportOptions options, File outputFile) 
        throws FormatException, IOException, DependencyException, ServiceException {
    int ptype = 0;
    int channels = 1;
    switch (context.imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            ptype = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            channels = 3;
            ptype = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            ptype = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            ptype = FormatTools.FLOAT;
            break;
    }
    String title = context.imp.getTitle();

    writer.setWriteSequentially(true);
    FileInfo fi = context.imp.getOriginalFileInfo();
    String xml = fi == null ? null : fi.description == null ? null :
        fi.description.indexOf("xml") == -1 ? null : fi.description;

    OMEXMLService service = null;
    IMetadata store = null;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(xml);
    }
    catch (DependencyException de) { }
    catch (ServiceException se) { }

    if (store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    if (root.sizeOfROIList()>0){
        while (root.sizeOfROIList() > 0) {
            ROI roi = root.getROI(0);
            root.removeROI(roi);
        }
        store.setRoot(root);
    }
    if (xml == null) {
        store.createRoot();
    }
    else if (store.getImageCount() > 1) {
        // the original dataset had multiple series
        // we need to modify the IMetadata to represent the correct series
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

        int series = 0;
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
                    series = index;
                    break;
                }
            }
        }
        else if (matchingSeries.size() == 1) series = matchingSeries.get(0);

        ome.xml.model.Image exportImage = root.getImage(series);
        List<ome.xml.model.Image> allImages = root.copyImageList();
        for (ome.xml.model.Image img : allImages) {
            if (!img.equals(exportImage)) {
                root.removeImage(img);
            }
        }
        store.setRoot(root);
    }

    store.setPixelsSizeX(new PositiveInteger(context.imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(context.imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(context.imp.getNSlices()), 0);
    store.setPixelsSizeC(new PositiveInteger(channels*context.imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(context.imp.getNFrames()), 0);

    try {
      // if a subset of the data was opened, the number of Channels
      // in the OME-XML may not match the ImagePlus channel count
      // channel count mismatches can cause problems when actually writing pixels
      service.removeChannels(service.getOMEMetadata(store), 0, context.imp.getNChannels());
    }
    catch (ServiceException e) {
    }

    if (store.getImageID(0) == null) {
        store.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (store.getPixelsID(0) == null) {
        store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }

    // reset the pixel type, unless the only change is signedness
    // this prevents problems if the user changed the bit depth of the image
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

    LUT[] luts = new LUT[context.imp.getNChannels()];

    for (int c=0; c<context.imp.getNChannels(); c++) {
        if (c >= store.getChannelCount(0) || store.getChannelID(0, c) == null) {
            String lsid = MetadataTools.createLSID("Channel", 0, c);
            store.setChannelID(lsid, 0, c);
        }
        store.setChannelSamplesPerPixel(new PositiveInteger(channels), 0, c);

        if (context.imp instanceof CompositeImage) {
            luts[c] = ((CompositeImage) context.imp).getChannelLut(c + 1);
        }
    }

    Calibration cal = context.imp.getCalibration();

    store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
    store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);

    if (context.imp.getImageStackSize() !=
            context.imp.getNChannels() * context.imp.getNSlices() * context.imp.getNFrames())
    {
        if (!context.windowless) {
            IJ.showMessageWithCancel("Bio-Formats Exporter Warning",
                    "The number of planes in the stack (" + context.imp.getImageStackSize() +
                    ") does not match the number of expected planes (" +
                    (context.imp.getNChannels() * context.imp.getNSlices() * context.imp.getNFrames()) + ")." +
                    "\nIf you select 'OK', only " + context.imp.getImageStackSize() +
                    " planes will be exported. If you wish to export all of the " +
                    "planes,\nselect 'Cancel' and convert the Image5D window " +
                    "to a stack.");
        }
        store.setPixelsSizeZ(new PositiveInteger(context.imp.getImageStackSize()), 0);
        store.setPixelsSizeC(new PositiveInteger(1), 0);
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }

    Object info = context.imp.getProperty("Info");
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

                    if (key.endsWith("BitsPerPixel")) {
                        writer.setValidBitsPerPixel(Integer.parseInt(value));
                    }
                }
            }
        }
    }
    try {
      service.populateOriginalMetadata(service.getOMEMetadata(store), originalMetadata);
    }
    catch (ServiceException e) {
      IJ.log("Could not populate original metadata");
      IJ.log(DebugTools.getStackTrace(e));
    }

    // NB: Animation rate code copied from ij.plugin.Animator#doOptions().
    final int rate;
    if (cal.fps != 0.0) {
        rate = (int) cal.fps;
    }
    else if (cal.frameInterval != 0.0 && cal.getTimeUnit().equals("sec")) {
        rate = (int) (1.0 / cal.frameInterval);
    }
    else {
        // NB: Code from ij.plugin.Animator#animationRate initializer.
        // The value is 7 by default in ImageJ, so must be 7 here as well.
        rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
    }
    if (rate > 0) writer.setFramesPerSecond(rate);

    String[] outputFiles = new String[] {context.outfile};

    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (options.splitZ || options.splitC || options.splitT) {
        int nFiles = 1;
        if (options.splitZ) {
            nFiles *= sizeZ;
        }
        if (options.splitC) {
            nFiles *= sizeC;
        }
        if (options.splitT) {
            nFiles *= sizeT;
        }

        outputFiles = new String[nFiles];

        int dot = context.outfile.indexOf(".", context.outfile.lastIndexOf(File.separator));
        String base = context.outfile.substring(0, dot);
        String ext = context.outfile.substring(dot);

        int nextFile = 0;
        for (int t=0; t<(options.splitT ? sizeT : 1); t++) {
            for (int z=0; z<(options.splitZ ? sizeZ : 1); z++) {
                for (int c=0; c<(options.splitC ? sizeC : 1); c++) {
                    int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ*sizeC*sizeT, z, c, t);
                    String pattern = base + (options.splitZ ? "_Z%z" : "") + (options.splitC ? "_C%c" : "") + (options.splitT ? "_T%t" : "") + ext;
                    outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, options.padded);
                }
            }
        }
    }

    if (!writer.getFormat().startsWith("OME")) {
        if (options.splitZ) {
            store.setPixelsSizeZ(new PositiveInteger(1), 0);
        }
        if (options.splitC) {
            store.setPixelsSizeC(new PositiveInteger(1), 0);
        }
        if (options.splitT) {
            store.setPixelsSizeT(new PositiveInteger(1), 0);
        }
    }

    ImageMetadata metadata = new ImageMetadata();
    metadata.store = store;
    metadata.sizeZ = sizeZ;
    metadata.sizeC = sizeC;
    metadata.sizeT = sizeT;
    metadata.ptype = ptype;
    metadata.luts = luts;
    metadata.applyCalibrationFunction = applyCalibrationFunction;
    options.outputFiles = outputFiles;
    
    return metadata;
}

private void writeImage(IFormatWriter writer, ExportContext context, ExportOptions options, ImageMetadata metadata) 
        throws FormatException, IOException {
    String[] codecs = writer.getCompressionTypes();
    ImageProcessor proc = context.imp.getImageStack().getProcessor(1);
    Image firstImage = proc.createImage();
    firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
    int thisType = AWTImageTools.getPixelType((BufferedImage) firstImage);
    if (proc instanceof ColorProcessor) {
        thisType = FormatTools.UINT8;
    }
    else if (proc instanceof ShortProcessor) {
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
            GenericDialog gd =
                    new GenericDialog("Bio-Formats Exporter Options");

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
    
    boolean in = false;
    if (options.outputFiles.length > 1) {
        for (int i = 0; i < options.outputFiles.length; i++) {
            if (new File(options.outputFiles[i]).exists()) {
                IJ.error(options.outputFiles[i] + " already exists");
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
        //Delete the files overwrite does not correctly work
        for (int i = 0; i < options.outputFiles.length; i++) {
            new File(options.outputFiles[i]).delete();
        }
    }
    else if (in) {
      IJ.error("Some files already exist; delete them and try again.");
      return;
    }
    
    //We are now ready to write the image
    if (new File(context.outfile) != null) new File(context.outfile).delete(); //delete the file.
    if (context.compression != null) {
        writer.setCompression(context.compression);
    }
    //Save ROI's
    if (context.saveRoi != null && context.saveRoi.booleanValue()) {
        ROIHandler.saveROIs(metadata.store);
    }
    writer.setMetadataRetrieve(metadata.store);
    // convert and save slices

    int size = context.imp.getImageStackSize();
    ImageStack is = context.imp.getImageStack();
    boolean doStack = writer.canDoStacks() && size > 1;
    int start = doStack ? 0 : context.imp.getCurrentSlice() - 1;
    int end = doStack ? size : start + 1;

    boolean littleEndian = false;
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null)
    {
      littleEndian = !writer.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
    }
    else if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
      littleEndian = !writer.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
    }
    byte[] plane = null;
    writer.setInterleaved(false);

    int[] no = new int[options.outputFiles.length];
    for (int i=start; i<end; i++) {
        if (doStack) {
            BF.status(false, "Saving plane " + (i + 1) + "/" + size);
            BF.progress(false, i, size);
        }
        else BF.status(false, "Saving image");
        proc = is.getProcessor(i + 1);

        if (proc instanceof RecordedImageProcessor) {
            proc = ((RecordedImageProcessor) proc).getChild();
        }

        int x = proc.getWidth();
        int y = proc.getHeight();

        if (proc instanceof ByteProcessor) {
            if (metadata.applyCalibrationFunction) {
              // don't alter 'pixels' directly as that will
              // affect the open ImagePlus
              byte[] pixels = (byte[]) proc.getPixels();
              plane = new byte[pixels.length];
              float[] calibration = proc.getCalibrationTable();
              for (int pixel=0; pixel<pixels.length; pixel++) {
                plane[pixel] = (byte) calibration[pixels[pixel] & 0xff];
              }
            }
            else {
              plane = (byte[]) proc.getPixels();
            }
        }
        else if (proc instanceof ShortProcessor) {
            short[] pixels = (short[]) proc.getPixels();
            if (metadata.applyCalibrationFunction) {
              // don't alter 'pixels' directly as that will
              // affect the open ImagePlus
              plane = new byte[pixels.length * 2];
              float[] calibration = proc.getCalibrationTable();
              for (int pixel=0; pixel<pixels.length; pixel++) {
                short v = (short) calibration[pixels[pixel] & 0xffff];
                DataTools.unpackBytes(
                  v, plane, pixel * 2, 2, littleEndian);
              }
            }
            else {
              plane = DataTools.shortsToBytes(pixels, littleEndian);
            }
        }
        else if (proc instanceof FloatProcessor) {
            plane = DataTools.floatsToBytes(
                    (float[]) proc.getPixels(), littleEndian);
        }
        else if (proc instanceof ColorProcessor) {
            byte[][] pix = new byte[3][x*y];
            ((ColorProcessor) proc).getRGB(pix[0], pix[1], pix[2]);
            plane = new byte[3 * x * y];
            System.arraycopy(pix[0], 0, plane, 0, x * y);
            System.arraycopy(pix[1], 0, plane, x * y, x * y);
            System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);

            if (i == start) {
                metadata.sizeC /= 3;
            }
        }

        int fileIndex = 0;
        if (doStack) {
            int[] coords =
                    FormatTools.getZCTCoords(ORDER, metadata.sizeZ, metadata.sizeC, metadata.sizeT, size, i);
            int realZ = metadata.sizeZ;
            int realC = metadata.sizeC;
            int realT = metadata.sizeT;

            if (!options.splitZ) {
                coords[0] = 0;
                realZ = 1;
            }
            if (!options.splitC) {
                coords[1] = 0;
                realC = 1;
            }
            if (!options.splitT) {
                coords[2] = 0;
                realT = 1;
            }
            fileIndex = FormatTools.getIndex(ORDER, realZ, realC, realT,
                    realZ * realC * realT, coords[0], coords[1], coords[2]);
        }

        if (notSupportedType) {
            IJ.error("Pixel type not supported by this format.");
        }
        else {
            writer.changeOutputFile(options.outputFiles[fileIndex]);

            int currentChannel = FormatTools.getZCTCoords(
                    ORDER, metadata.sizeZ, metadata.sizeC, metadata.sizeT, context.imp.getStackSize(), i)[1];

            // only save the lookup table if it is not the default grayscale LUT
            // saving a LUT for every plane can cause performance issues,
            // especially for 16 bit data
            // see https://trello.com/c/Qk6NBnPs/92-imagej-ome-tiff-writing-performance
            if (!proc.isDefaultLut() && (context.noLookupTables == null || !context.noLookupTables)) {
                if (metadata.luts[currentChannel] != null) {
                    // expand to 16-bit LUT if necessary

                    int bpp = FormatTools.getBytesPerPixel(thisType);
                    if (bpp == 1) {
                        writer.setColorModel(metadata.luts[currentChannel]);
                    }
                    else if (bpp == 2) {
                        int lutSize = metadata.luts[currentChannel].getMapSize();
                        byte[][] lut = new byte[3][lutSize];
                        metadata.luts[currentChannel].getReds(lut[0]);
                        metadata.luts[currentChannel].getGreens(lut[1]);
                        metadata.luts[currentChannel].getBlues(lut[2]);

                        short[][] newLut = new short[3][65536];
                        int bins = newLut[0].length / lut[0].length;
                        for (int c=0; c<newLut.length; c++) {
                            for (int q=0; q<newLut[c].length; q++) {
                                int index = q / bins;
                                newLut[c][q] = (short) ((lut[c][index] * lut[0].length) + (q % bins));
                            }
                        }

                        writer.setColorModel(new Index16ColorModel(16, newLut[0].length,
                            newLut, littleEndian));
                    }
                }
                else {
                    writer.setColorModel(proc.getColorModel());
                }
            }
            writer.saveBytes(no[fileIndex]++, plane);
        }
    }
    writer.close();
}