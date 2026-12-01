public void run() {
    ExportOptions options = readExportOptions();

    if (options.windowless && isEmpty(options.outfile)) {
        options.outfile = createWindowlessOutputFile();
    }

    OutputSelection output = selectOutput(options.outfile);
    if (output == null) {
        return;
    }
    options.outfile = output.path;

    applyWindowlessDefaults(options);
    if (!configureFileSplitting(options)) {
        return;
    }

    exportImage(output.file, options);
}

private ExportOptions readExportOptions() {
    ExportOptions options = new ExportOptions();

    if (plugin.arg != null) {
        String argument = plugin.arg;

        options.outfile = Macro.getValue(argument, "outfile", null);
        options.splitZ = getBooleanValue(argument, "splitZ", null);
        options.splitC = getBooleanValue(argument, "splitC", null);
        options.splitT = getBooleanValue(argument, "splitT", null);
        options.padded = getBooleanValue(argument, "padded", null);
        options.saveRoi = getBooleanValue(argument, "saveRoi", null);
        options.compression = Macro.getValue(argument, "compression", null);
        options.windowless = getBooleanValue(argument, "windowless", Boolean.FALSE);
        options.noLookupTables =
                getBooleanValue(argument, "skip_luts", Boolean.FALSE);

        selectImage(Macro.getValue(argument, "imageid", null));
        plugin.arg = null;
    }

    if (options.outfile == null) {
        String macroOptions = Macro.getOptions();
        if (macroOptions != null) {
            options.outfile = Macro.getValue(macroOptions, "save", null);
        }
    }

    return options;
}

private Boolean getBooleanValue(
        String argument, String key, Boolean defaultValue) {
    String value = Macro.getValue(argument, key, null);
    return value == null ? defaultValue : Boolean.valueOf(value);
}

private void selectImage(String imageId) {
    if (imageId == null) {
        return;
    }

    try {
        ImagePlus selectedImage =
                WindowManager.getImage(Integer.parseInt(imageId));
        if (selectedImage != null) {
            imp = selectedImage;
        }
    }
    catch (RuntimeException ignored) {
        // Use the current ImagePlus.
    }
}

private String createWindowlessOutputFile() {
    File temporaryFile = null;

    try {
        String baseName = removeExtension(imp.getTitle());
        String outputName = baseName + ".ome.tif";

        temporaryFile = File.createTempFile(baseName, ".ome.tif");
        File directory = temporaryFile.getParentFile();
        deleteFileNamed(directory, outputName);

        String path = new File(directory, outputName).getAbsolutePath();
        if (Recorder.record) {
            Recorder.recordPath("outputfile", path);
        }
        IJ.log("exporter outputfile " + path);
        return path;
    }
    catch (IOException ignored) {
        return null;
    }
    finally {
        if (temporaryFile != null) {
            temporaryFile.delete();
        }
    }
}

private void deleteFileNamed(File directory, String fileName) {
    File[] files = directory == null ? null : directory.listFiles();
    if (files == null) {
        return;
    }

    for (File file : files) {
        if (fileName.equals(file.getName())) {
            file.delete();
            return;
        }
    }
}

private OutputSelection selectOutput(String outfile) {
    if (!isEmpty(outfile)) {
        return new OutputSelection(new File(outfile), outfile);
    }

    JFileChooser chooser = createOutputFileChooser();
    if (chooser.showSaveDialog(IJ.getInstance()) !=
            JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }

    File selectedFile = ensureSelectedExtension(
            chooser.getSelectedFile(), chooser.getFileFilter());

    if (selectedFile.exists() && !confirmReplacement(chooser, selectedFile)) {
        Macro.abort();
        return null;
    }

    File directory = chooser.getCurrentDirectory();
    if (directory == null || selectedFile == null) {
        return null;
    }

    String directoryPath = directory.getPath() + File.separator;
    OpenDialog.setDefaultDirectory(directoryPath);

    if (Recorder.record) {
        Recorder.recordPath("save", selectedFile.getAbsolutePath());
    }

    return new OutputSelection(
            selectedFile, selectedFile.getAbsolutePath());
}

private JFileChooser createOutputFileChooser() {
    JFileChooser chooser =
            GUITools.buildFileChooser(new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }

    FileFilter defaultFilter = findDefaultOutputFilter(
            chooser.getChoosableFileFilters());
    if (defaultFilter != null) {
        chooser.setFileFilter(defaultFilter);
    }

    return chooser;
}

private FileFilter findDefaultOutputFilter(FileFilter[] filters) {
    FileFilter firstExtensionFilter = null;

    for (FileFilter filter : filters) {
        if (!(filter instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter extensionFilter =
                (ExtensionFileFilter) filter;
        if (firstExtensionFilter == null) {
            firstExtensionFilter = extensionFilter;
        }
        if ("ome.tif".equals(extensionFilter.getExtension())) {
            return extensionFilter;
        }
    }

    return firstExtensionFilter;
}

private File ensureSelectedExtension(File file, FileFilter filter) {
    if (file == null || file.exists() ||
            !(filter instanceof ExtensionFileFilter)) {
        return file;
    }

    String[] extensions =
            ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0) {
        return file;
    }

    String lowerName = file.getName().toLowerCase();
    for (String extension : extensions) {
        if (lowerName.endsWith("." + extension.toLowerCase())) {
            return file;
        }
    }

    return new File(file.getAbsolutePath() + "." + extensions[0]);
}

private boolean confirmReplacement(
        java.awt.Component parent, File file) {
    int result = JOptionPane.showConfirmDialog(
            parent,
            "The file " + file.getName() + " already exists. \n" +
                    "Would you like to replace it?",
            "Replace?",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);

    return result == JOptionPane.OK_OPTION;
}

private void applyWindowlessDefaults(ExportOptions options) {
    if (!options.windowless) {
        return;
    }

    options.splitZ = defaultFalse(options.splitZ);
    options.splitC = defaultFalse(options.splitC);
    options.splitT = defaultFalse(options.splitT);
    options.padded = defaultFalse(options.padded);
    options.noLookupTables = defaultFalse(options.noLookupTables);
}

private Boolean defaultFalse(Boolean value) {
    return value == null ? Boolean.FALSE : value;
}

private boolean configureFileSplitting(ExportOptions options) {
    if (options.splitZ != null &&
            options.splitC != null &&
            options.splitT != null) {
        if (options.padded == null) {
            options.padded = Boolean.FALSE;
        }
        return true;
    }

    GenericDialog dialog =
            new GenericDialog("Bio-Formats Exporter - Multiple Files");
    dialog.addCheckbox(
            "Write_each_Z_section to a separate file", false);
    dialog.addCheckbox(
            "Write_each_timepoint to a separate file", false);
    dialog.addCheckbox(
            "Write_each_channel to a separate file", false);
    dialog.addCheckbox(
            "Use zero padding for filename indexes", false);
    dialog.addCheckbox("Do_not_save_lookup_tables", false);

    Vector checkboxes = dialog.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1))
            .setVisible(false);

    dialog.showDialog();
    if (dialog.wasCanceled()) {
        return false;
    }

    options.splitZ = dialog.getNextBoolean();
    options.splitT = dialog.getNextBoolean();
    options.splitC = dialog.getNextBoolean();
    options.padded = dialog.getNextBoolean();
    options.noLookupTables = dialog.getNextBoolean();
    return true;
}

private void exportImage(File outputFile, ExportOptions options) {
    try (IFormatWriter writer =
                 new ImageWriter().getWriter(options.outfile)) {
        PixelDescription pixels = describePixels();
        writer.setWriteSequentially(true);

        MetadataContext metadata =
                createMetadata(writer, pixels);
        if (metadata == null) {
            return;
        }

        configureMetadata(metadata, writer, pixels, options.windowless);

        String[] outputFiles = createOutputFiles(
                options.outfile, metadata.store, options);

        if (!configureWriterOptions(writer, options, outputFiles)) {
            return;
        }

        if (!prepareOutputFiles(
                outputFile, outputFiles, options.windowless)) {
            return;
        }

        saveImage(
                writer,
                metadata,
                outputFiles,
                options);
    }
    catch (FormatException e) {
        WindowTools.reportException(e);
    }
    catch (IOException e) {
        WindowTools.reportException(e);
    }
}

private PixelDescription describePixels() {
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            return new PixelDescription(FormatTools.UINT8, 1);
        case ImagePlus.COLOR_RGB:
            return new PixelDescription(FormatTools.UINT8, 3);
        case ImagePlus.GRAY16:
            return new PixelDescription(FormatTools.UINT16, 1);
        case ImagePlus.GRAY32:
            return new PixelDescription(FormatTools.FLOAT, 1);
        default:
            return new PixelDescription(FormatTools.UINT8, 1);
    }
}

private MetadataContext createMetadata(
        IFormatWriter writer, PixelDescription pixels) {
    OMEXMLService service;
    IMetadata store;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(getOriginalXml());
    }
    catch (DependencyException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
    catch (ServiceException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    return new MetadataContext(service, store, pixels);
}

private String getOriginalXml() {
    FileInfo fileInfo = imp.getOriginalFileInfo();
    if (fileInfo == null || fileInfo.description == null) {
        return null;
    }

    return fileInfo.description.indexOf("xml") < 0
            ? null
            : fileInfo.description;
}

private void configureMetadata(
        MetadataContext context,
        IFormatWriter writer,
        PixelDescription pixels,
        boolean windowless) {
    IMetadata store = context.store;
    String xml = getOriginalXml();

    OMEXMLMetadataRoot root =
            (OMEXMLMetadataRoot) store.getRoot();
    removeExistingRois(root);
    store.setRoot(root);

    if (xml == null) {
        store.createRoot();
    }
    else if (store.getImageCount() > 1) {
        retainExportedSeries(store, root, pixels.pixelType);
    }

    setImageDimensions(store, pixels.channels);
    removeSurplusChannels(context);
    ensureMetadataIds(store);
    context.applyCalibrationFunction =
            configurePixelType(store, pixels.pixelType);
    configureBinaryData(store);
    context.luts = configureChannels(store, pixels.channels);
    configureCalibration(store);
    handlePlaneCountMismatch(store, windowless);
    populateOriginalMetadata(context, writer);
    configureFrameRate(writer);
}

private void removeExistingRois(OMEXMLMetadataRoot root) {
    while (root.sizeOfROIList() > 0) {
        root.removeROI(root.getROI(0));
    }
}

private void retainExportedSeries(
        IMetadata store,
        OMEXMLMetadataRoot root,
        int pixelType) {
    int series = findExportSeries(store, pixelType);
    ome.xml.model.Image exportImage = root.getImage(series);

    List<ome.xml.model.Image> images = root.copyImageList();
    for (ome.xml.model.Image image : images) {
        if (!image.equals(exportImage)) {
            root.removeImage(image);
        }
    }

    store.setRoot(root);
}

private int findExportSeries(IMetadata store, int pixelType) {
    List<Integer> matches = new ArrayList<Integer>();
    String title = imp.getTitle();

    for (int series = 0; series < store.getImageCount(); series++) {
        String type = store.getPixelsType(series).toString();
        if (FormatTools.pixelTypeFromString(type) != pixelType) {
            continue;
        }

        String imageName = store.getImageName(series);
        if (imageName != null && title.indexOf(imageName) >= 0) {
            matches.add(series);
        }
    }

    if (matches.size() == 1) {
        return matches.get(0);
    }
    if (matches.size() < 2) {
        return 0;
    }

    for (Integer candidate : matches) {
        if (isMostSpecificSeriesName(store, matches, candidate)) {
            return candidate;
        }
    }

    return 0;
}

private boolean isMostSpecificSeriesName(
        IMetadata store,
        List<Integer> matches,
        Integer candidate) {
    String name = store.getImageName(candidate);
    if (name == null) {
        return false;
    }

    for (Integer other : matches) {
        if (!candidate.equals(other)) {
            String otherName = store.getImageName(other);
            if (otherName != null && otherName.indexOf(name) >= 0) {
                return false;
            }
        }
    }

    return true;
}

private void setImageDimensions(IMetadata store, int samplesPerPixel) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(
            new PositiveInteger(samplesPerPixel * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void removeSurplusChannels(MetadataContext context) {
    try {
        context.service.removeChannels(
                context.service.getOMEMetadata(context.store),
                0,
                imp.getNChannels());
    }
    catch (ServiceException ignored) {
        // Existing metadata will be repaired while channels are configured.
    }
}

private void ensureMetadataIds(IMetadata store) {
    if (store.getImageID(0) == null) {
        store.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (store.getPixelsID(0) == null) {
        store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private boolean configurePixelType(IMetadata store, int pixelType) {
    try {
        int originalType = -1;
        if (store.getPixelsType(0) != null) {
            originalType = FormatTools.pixelTypeFromString(
                    store.getPixelsType(0).toString());
        }

        boolean typeMustChange =
                pixelType != originalType &&
                (store.getPixelsType(0) == null ||
                 !FormatTools.isSigned(originalType) ||
                 FormatTools.getBytesPerPixel(originalType) !=
                         FormatTools.getBytesPerPixel(pixelType));

        if (typeMustChange) {
            store.setPixelsType(
                    PixelType.fromString(
                            FormatTools.getPixelTypeString(pixelType)),
                    0);
            return false;
        }

        return originalType >= 0 &&
                FormatTools.isSigned(originalType);
    }
    catch (EnumerationException ignored) {
        return false;
    }
}

private void configureBinaryData(IMetadata store) {
    if (store.getPixelsBinDataCount(0) == 0 ||
            store.getPixelsBinDataBigEndian(0, 0) == null) {
        store.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
    }

    if (store.getPixelsDimensionOrder(0) == null) {
        try {
            store.setPixelsDimensionOrder(
                    DimensionOrder.fromString(ORDER), 0);
        }
        catch (EnumerationException ignored) {
            // Keep the existing dimension order.
        }
    }
}

private LUT[] configureChannels(
        IMetadata store, int samplesPerPixel) {
    LUT[] luts = new LUT[imp.getNChannels()];

    for (int channel = 0;
            channel < imp.getNChannels();
            channel++) {
        if (channel >= store.getChannelCount(0) ||
                store.getChannelID(0, channel) == null) {
            store.setChannelID(
                    MetadataTools.createLSID(
                            "Channel", 0, channel),
                    0,
                    channel);
        }

        store.setChannelSamplesPerPixel(
                new PositiveInteger(samplesPerPixel),
                0,
                channel);

        if (imp instanceof CompositeImage) {
            luts[channel] =
                    ((CompositeImage) imp).getChannelLut(channel + 1);
        }
    }

    return luts;
}

private void configureCalibration(IMetadata store) {
    Calibration calibration = imp.getCalibration();

    store.setPixelsPhysicalSizeX(
            FormatTools.getPhysicalSizeX(
                    calibration.pixelWidth,
                    calibration.getXUnit()),
            0);
    store.setPixelsPhysicalSizeY(
            FormatTools.getPhysicalSizeY(
                    calibration.pixelHeight,
                    calibration.getYUnit()),
            0);
    store.setPixelsPhysicalSizeZ(
            FormatTools.getPhysicalSizeZ(
                    calibration.pixelDepth,
                    calibration.getZUnit()),
            0);
    store.setPixelsTimeIncrement(
            FormatTools.getTime(
                    Double.valueOf(calibration.frameInterval),
                    calibration.getTimeUnit()),
            0);
}

private void handlePlaneCountMismatch(
        IMetadata store, boolean windowless) {
    int expectedPlanes =
            imp.getNChannels() *
            imp.getNSlices() *
            imp.getNFrames();
    int actualPlanes = imp.getImageStackSize();

    if (actualPlanes == expectedPlanes) {
        return;
    }

    if (!windowless) {
        IJ.showMessageWithCancel(
                "Bio-Formats Exporter Warning",
                "The number of planes in the stack (" +
                        actualPlanes +
                        ") does not match the number of expected planes (" +
                        expectedPlanes + ")." +
                        "\nIf you select 'OK', only " +
                        actualPlanes +
                        " planes will be exported. If you wish to export all " +
                        "of the planes,\nselect 'Cancel' and convert the " +
                        "Image5D window to a stack.");
    }

    store.setPixelsSizeZ(new PositiveInteger(actualPlanes), 0);
    store.setPixelsSizeC(new PositiveInteger(1), 0);
    store.setPixelsSizeT(new PositiveInteger(1), 0);
}

private void populateOriginalMetadata(
        MetadataContext context, IFormatWriter writer) {
    Hashtable<String, Object> metadata =
            parseOriginalMetadata(writer);

    try {
        context.service.populateOriginalMetadata(
                context.service.getOMEMetadata(context.store),
                metadata);
    }
    catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private Hashtable<String, Object> parseOriginalMetadata(
        IFormatWriter writer) {
    Hashtable<String, Object> metadata =
            new Hashtable<String, Object>();
    Object info = imp.getProperty("Info");

    if (info == null) {
        return metadata;
    }

    String[] lines = info.toString().split("\n");
    for (String line : lines) {
        int separator = line.lastIndexOf("=");
        if (separator <= 0) {
            continue;
        }

        String key = line.substring(0, separator).trim();
        String value = line.substring(separator + 1).trim();
        metadata.put(key, value);

        if (key.endsWith("BitsPerPixel")) {
            try {
                writer.setValidBitsPerPixel(Integer.parseInt(value));
            }
            catch (NumberFormatException ignored) {
                // Ignore malformed original metadata.
            }
        }
    }

    return metadata;
}

private void configureFrameRate(IFormatWriter writer) {
    Calibration calibration = imp.getCalibration();
    int rate;

    if (calibration.fps != 0.0) {
        rate = (int) calibration.fps;
    }
    else if (calibration.frameInterval != 0.0 &&
            "sec".equals(calibration.getTimeUnit())) {
        rate = (int) (1.0 / calibration.frameInterval);
    }
    else {
        rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
    }

    if (rate > 0) {
        writer.setFramesPerSecond(rate);
    }
}

private String[] createOutputFiles(
        String outfile,
        IMetadata store,
        ExportOptions options) {
    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    if (!options.splitZ &&
            !options.splitC &&
            !options.splitT) {
        return new String[] { outfile };
    }

    int fileCount =
            (options.splitZ ? sizeZ : 1) *
            (options.splitC ? sizeC : 1) *
            (options.splitT ? sizeT : 1);

    String[] files = new String[fileCount];
    String[] pathParts = splitPathExtension(outfile);
    String pattern =
            pathParts[0] +
            (options.splitZ ? "_Z%z" : "") +
            (options.splitC ? "_C%c" : "") +
            (options.splitT ? "_T%t" : "") +
            pathParts[1];

    int nextFile = 0;
    for (int t = 0; t < (options.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (options.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (options.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(
                        ORDER,
                        sizeZ,
                        sizeC,
                        sizeT,
                        sizeZ * sizeC * sizeT,
                        z,
                        c,
                        t);

                files[nextFile++] = FormatTools.getFilename(
                        0,
                        index,
                        store,
                        pattern,
                        Boolean.TRUE.equals(options.padded));
            }
        }
    }

    return files;
}

private String[] splitPathExtension(String path) {
    int separator = path.lastIndexOf(File.separator);
    int dot = path.indexOf(".", separator + 1);

    if (dot < 0) {
        return new String[] { path, "" };
    }

    return new String[] {
            path.substring(0, dot),
            path.substring(dot)
    };
}

private boolean configureWriterOptions(
        IFormatWriter writer,
        ExportOptions options,
        String[] outputFiles) {
    reduceSplitMetadataDimensions(writer, options);

    int pixelType = getWriterPixelType();
    if (!writer.isSupportedType(pixelType)) {
        IJ.error(
                "Pixel type (" +
                FormatTools.getPixelTypeString(pixelType) +
                ") not supported by this format.");
        return false;
    }

    if (!selectCompression(writer, options)) {
        return false;
    }

    if (options.compression != null) {
        writer.setCompression(options.compression);
    }

    return true;
}

private void reduceSplitMetadataDimensions(
        IFormatWriter writer, ExportOptions options) {
    if (writer.getFormat().startsWith("OME")) {
        return;
    }

    IMetadata store = (IMetadata) writer.getMetadataRetrieve();
    if (store == null) {
        return;
    }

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

private int getWriterPixelType() {
    ImageProcessor processor =
            imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    image = AWTImageTools.makeBuffered(
            image, processor.getColorModel());

    if (processor instanceof ColorProcessor) {
        return FormatTools.UINT8;
    }
    if (processor instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }

    return AWTImageTools.getPixelType((BufferedImage) image);
}

private boolean selectCompression(
        IFormatWriter writer, ExportOptions options) {
    String[] codecs = writer.getCompressionTypes();
    if (codecs == null || codecs.length <= 1) {
        return true;
    }

    if (contains(codecs, options.compression)) {
        return true;
    }

    if (options.windowless) {
        return true;
    }

    GenericDialog dialog =
            new GenericDialog("Bio-Formats Exporter Options");
    dialog.addChoice("Compression type: ", codecs, codecs[0]);
    dialog.addCheckbox(
            "Export ROIs",
            options.saveRoi == null || options.saveRoi);
    dialog.showDialog();

    if (dialog.wasCanceled()) {
        return false;
    }

    options.saveRoi = dialog.getNextBoolean();
    options.compression = dialog.getNextChoice();
    return true;
}

private boolean contains(String[] values, String value) {
    if (value == null) {
        return false;
    }

    for (String candidate : values) {
        if (candidate.equals(value)) {
            return true;
        }
    }

    return false;
}

private boolean prepareOutputFiles(
        File selectedFile,
        String[] outputFiles,
        boolean windowless) {
    boolean filesExist = outputFiles.length > 1 &&
            anyFileExists(outputFiles);

    if (filesExist && windowless) {
        IJ.error(
                "Some files already exist; delete them and try again.");
        return false;
    }

    if (filesExist && !confirmMultipleFileReplacement()) {
        return false;
    }

    if (filesExist) {
        deleteFiles(outputFiles);
    }

    if (selectedFile != null) {
        selectedFile.delete();
    }

    return true;
}

private boolean anyFileExists(String[] files) {
    for (String file : files) {
        if (new File(file).exists()) {
            IJ.error(file + " already exists");
            return true;
        }
    }
    return false;
}

private boolean confirmMultipleFileReplacement() {
    int result = JOptionPane.showConfirmDialog(
            null,
            "Some files already exist. \n" +
                    "Would you like to replace them?",
            "Replace?",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);

    return result == JOptionPane.OK_OPTION;
}

private void deleteFiles(String[] files) {
    for (String file : files) {
        new File(file).delete();
    }
}

private void saveImage(
        IFormatWriter writer,
        MetadataContext metadata,
        String[] outputFiles,
        ExportOptions options)
        throws FormatException, IOException {
    if (Boolean.TRUE.equals(options.saveRoi)) {
        ROIHandler.saveROIs(metadata.store);
    }

    writer.setMetadataRetrieve(metadata.store);
    writer.setInterleaved(false);

    ImageStack stack = imp.getImageStack();
    int stackSize = imp.getImageStackSize();
    boolean writeStack = writer.canDoStacks() && stackSize > 1;
    int start = writeStack ? 0 : imp.getCurrentSlice() - 1;
    int end = writeStack ? stackSize : start + 1;

    int sizeZ = metadata.store.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.store.getPixelsSizeC(0).getValue();
    int sizeT = metadata.store.getPixelsSizeT(0).getValue();
    boolean littleEndian = isLittleEndian(writer);
    int writerPixelType = getWriterPixelType();
    int[] outputPlaneNumbers = new int[outputFiles.length];

    for (int planeIndex = start;
            planeIndex < end;
            planeIndex++) {
        reportProgress(writeStack, planeIndex, stackSize);

        ImageProcessor processor =
                unwrapProcessor(stack.getProcessor(planeIndex + 1));
        byte[] plane = createPlane(
                processor,
                littleEndian,
                metadata.applyCalibrationFunction);

        int coordinateSizeC =
                processor instanceof ColorProcessor
                ? sizeC / 3
                : sizeC;

        int fileIndex = getOutputFileIndex(
                planeIndex,
                writeStack,
                sizeZ,
                coordinateSizeC,
                sizeT,
                stackSize,
                options);

        writer.changeOutputFile(outputFiles[fileIndex]);

        applyLookupTable(
                writer,
                processor,
                metadata.luts,
                planeIndex,
                sizeZ,
                coordinateSizeC,
                sizeT,
                stackSize,
                writerPixelType,
                littleEndian,
                options.noLookupTables);

        writer.saveBytes(
                outputPlaneNumbers[fileIndex]++,
                plane);
    }
}

private boolean isLittleEndian(IFormatWriter writer) {
    Boolean bigEndian =
            writer.getMetadataRetrieve().getPixelsBigEndian(0);
    if (bigEndian != null) {
        return !bigEndian;
    }

    if (writer.getMetadataRetrieve()
            .getPixelsBinDataCount(0) > 0) {
        Boolean binDataBigEndian = writer.getMetadataRetrieve()
                .getPixelsBinDataBigEndian(0, 0);
        return binDataBigEndian != null && !binDataBigEndian;
    }

    return false;
}

private void reportProgress(
        boolean stack, int index, int size) {
    if (stack) {
        BF.status(
                false,
                "Saving plane " + (index + 1) + "/" + size);
        BF.progress(false, index, size);
    }
    else {
        BF.status(false, "Saving image");
    }
}

private ImageProcessor unwrapProcessor(ImageProcessor processor) {
    if (processor instanceof RecordedImageProcessor) {
        return ((RecordedImageProcessor) processor).getChild();
    }
    return processor;
}

private byte[] createPlane(
        ImageProcessor processor,
        boolean littleEndian,
        boolean applyCalibration) {
    if (processor instanceof ByteProcessor) {
        return createBytePlane(processor, applyCalibration);
    }
    if (processor instanceof ShortProcessor) {
        return createShortPlane(
                processor, littleEndian, applyCalibration);
    }
    if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes(
                (float[]) processor.getPixels(), littleEndian);
    }
    if (processor instanceof ColorProcessor) {
        return createRgbPlane((ColorProcessor) processor);
    }

    throw new IllegalArgumentException(
            "Unsupported processor: " +
            processor.getClass().getName());
}

private byte[] createBytePlane(
        ImageProcessor processor, boolean applyCalibration) {
    byte[] pixels = (byte[]) processor.getPixels();
    if (!applyCalibration) {
        return pixels;
    }

    byte[] plane = new byte[pixels.length];
    float[] calibration = processor.getCalibrationTable();
    for (int i = 0; i < pixels.length; i++) {
        plane[i] = (byte) calibration[pixels[i] & 0xff];
    }
    return plane;
}

private byte[] createShortPlane(
        ImageProcessor processor,
        boolean littleEndian,
        boolean applyCalibration) {
    short[] pixels = (short[]) processor.getPixels();
    if (!applyCalibration) {
        return DataTools.shortsToBytes(pixels, littleEndian);
    }

    byte[] plane = new byte[pixels.length * 2];
    float[] calibration = processor.getCalibrationTable();

    for (int i = 0; i < pixels.length; i++) {
        short value =
                (short) calibration[pixels[i] & 0xffff];
        DataTools.unpackBytes(
                value, plane, i * 2, 2, littleEndian);
    }

    return plane;
}

private byte[] createRgbPlane(ColorProcessor processor) {
    int pixelCount =
            processor.getWidth() * processor.getHeight();
    byte[][] channels = new byte[3][pixelCount];
    processor.getRGB(
            channels[0], channels[1], channels[2]);

    byte[] plane = new byte[3 * pixelCount];
    System.arraycopy(
            channels[0], 0, plane, 0, pixelCount);
    System.arraycopy(
            channels[1], 0, plane, pixelCount, pixelCount);
    System.arraycopy(
            channels[2], 0, plane, 2 * pixelCount, pixelCount);
    return plane;
}

private int getOutputFileIndex(
        int planeIndex,
        boolean writeStack,
        int sizeZ,
        int sizeC,
        int sizeT,
        int stackSize,
        ExportOptions options) {
    if (!writeStack) {
        return 0;
    }

    int[] coordinates = FormatTools.getZCTCoords(
            ORDER,
            sizeZ,
            sizeC,
            sizeT,
            stackSize,
            planeIndex);

    int fileSizeZ = options.splitZ ? sizeZ : 1;
    int fileSizeC = options.splitC ? sizeC : 1;
    int fileSizeT = options.splitT ? sizeT : 1;

    if (!options.splitZ) {
        coordinates[0] = 0;
    }
    if (!options.splitC) {
        coordinates[1] = 0;
    }
    if (!options.splitT) {
        coordinates[2] = 0;
    }

    return FormatTools.getIndex(
            ORDER,
            fileSizeZ,
            fileSizeC,
            fileSizeT,
            fileSizeZ * fileSizeC * fileSizeT,
            coordinates[0],
            coordinates[1],
            coordinates[2]);
}

private void applyLookupTable(
        IFormatWriter writer,
        ImageProcessor processor,
        LUT[] luts,
        int planeIndex,
        int sizeZ,
        int sizeC,
        int sizeT,
        int stackSize,
        int pixelType,
        boolean littleEndian,
        Boolean noLookupTables) {
    if (processor.isDefaultLut() ||
            Boolean.TRUE.equals(noLookupTables)) {
        return;
    }

    int channel = FormatTools.getZCTCoords(
            ORDER,
            sizeZ,
            sizeC,
            sizeT,
            stackSize,
            planeIndex)[1];

    if (channel < luts.length && luts[channel] != null) {
        setChannelLookupTable(
                writer,
                luts[channel],
                pixelType,
                littleEndian);
    }
    else {
        writer.setColorModel(processor.getColorModel());
    }
}

private void setChannelLookupTable(
        IFormatWriter writer,
        LUT lut,
        int pixelType,
        boolean littleEndian) {
    int bytesPerPixel =
            FormatTools.getBytesPerPixel(pixelType);

    if (bytesPerPixel == 1) {
        writer.setColorModel(lut);
    }
    else if (bytesPerPixel == 2) {
        writer.setColorModel(
                create16BitColorModel(lut, littleEndian));
    }
}

private Index16ColorModel create16BitColorModel(
        LUT source, boolean littleEndian) {
    int sourceSize = source.getMapSize();
    byte[][] sourceLut = new byte[3][sourceSize];
    source.getReds(sourceLut[0]);
    source.getGreens(sourceLut[1]);
    source.getBlues(sourceLut[2]);

    short[][] expanded = new short[3][65536];
    int bins = expanded[0].length / sourceSize;

    for (int channel = 0;
            channel < expanded.length;
            channel++) {
        for (int index = 0;
                index < expanded[channel].length;
                index++) {
            int sourceIndex = index / bins;
            expanded[channel][index] = (short) (
                    (sourceLut[channel][sourceIndex] * sourceSize) +
                    (index % bins));
        }
    }

    return new Index16ColorModel(
            16,
            expanded[0].length,
            expanded,
            littleEndian);
}

private boolean isEmpty(String value) {
    return value == null || value.length() == 0;
}

private static final class ExportOptions {
    private String outfile;
    private Boolean splitZ;
    private Boolean splitC;
    private Boolean splitT;
    private Boolean padded;
    private Boolean saveRoi;
    private String compression;
    private Boolean noLookupTables;
    private Boolean windowless = Boolean.FALSE;
}

private static final class OutputSelection {
    private final File file;
    private final String path;

    private OutputSelection(File file, String path) {
        this.file = file;
        this.path = path;
    }
}

private static final class PixelDescription {
    private final int pixelType;
    private final int channels;

    private PixelDescription(int pixelType, int channels) {
        this.pixelType = pixelType;
        this.channels = channels;
    }
}

private static final class MetadataContext {
    private final OMEXMLService service;
    private final IMetadata store;
    private final PixelDescription pixels;
    private boolean applyCalibrationFunction;
    private LUT[] luts;

    private MetadataContext(
            OMEXMLService service,
            IMetadata store,
            PixelDescription pixels) {
        this.service = service;
        this.store = store;
        this.pixels = pixels;
    }
}