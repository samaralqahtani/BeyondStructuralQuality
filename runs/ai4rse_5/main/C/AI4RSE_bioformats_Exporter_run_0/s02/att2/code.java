public void run() {
    ExportOptions options = readExportOptions();

    if (options.outputPath == null) {
        options.outputPath = readMacroSavePath();
    }
    if (options.windowless && isEmpty(options.outputPath)) {
        options.outputPath = createWindowlessOutputPath();
    }
    if (isEmpty(options.outputPath)) {
        options.outputPath = chooseOutputPath();
        if (options.outputPath == null) {
            return;
        }
    }

    applyWindowlessDefaults(options);
    if (!configureFileSplitting(options)) {
        return;
    }

    try {
        exportImage(options);
    }
    catch (FormatException e) {
        WindowTools.reportException(e);
    }
    catch (IOException e) {
        WindowTools.reportException(e);
    }
}

private ExportOptions readExportOptions() {
    ExportOptions options = new ExportOptions();
    if (plugin.arg == null) {
        return options;
    }

    String arguments = plugin.arg;
    options.outputPath = Macro.getValue(arguments, "outfile", null);
    options.splitZ = readBoolean(arguments, "splitZ", null);
    options.splitC = readBoolean(arguments, "splitC", null);
    options.splitT = readBoolean(arguments, "splitT", null);
    options.padded = readBoolean(arguments, "padded", null);
    options.saveRoi = readBoolean(arguments, "saveRoi", null);
    options.compression = Macro.getValue(arguments, "compression", null);
    options.windowless = Boolean.TRUE.equals(
        readBoolean(arguments, "windowless", Boolean.FALSE));
    options.skipLookupTables =
        readBoolean(arguments, "skip_luts", Boolean.FALSE);

    selectImage(Macro.getValue(arguments, "imageid", null));
    plugin.arg = null;
    return options;
}

private Boolean readBoolean(
    String arguments, String name, Boolean defaultValue)
{
    String value = Macro.getValue(arguments, name, null);
    return value == null ? defaultValue : Boolean.valueOf(value);
}

private void selectImage(String imageId) {
    if (imageId == null) {
        return;
    }

    try {
        ImagePlus selected =
            WindowManager.getImage(Integer.parseInt(imageId));
        if (selected != null) {
            imp = selected;
        }
    }
    catch (NumberFormatException ignored) {
        // Keep the current image.
    }
}

private String readMacroSavePath() {
    String options = Macro.getOptions();
    return options == null
        ? null
        : Macro.getValue(options, "save", null);
}

private String createWindowlessOutputPath() {
    File temporaryFile = null;
    try {
        String baseName = removeExtension(imp.getTitle());
        String outputName = baseName + ".ome.tif";
        temporaryFile = File.createTempFile(baseName, ".ome.tif");

        File parent = temporaryFile.getParentFile();
        deleteFileNamed(parent, outputName);

        String path = new File(parent, outputName).getAbsolutePath();
        if (Recorder.record) {
            Recorder.recordPath("outputfile", path);
        }
        IJ.log("exporter outputfile " + path);
        return path;
    }
    catch (Exception ignored) {
        return null;
    }
    finally {
        if (temporaryFile != null) {
            temporaryFile.delete();
        }
    }
}

private void deleteFileNamed(File directory, String name) {
    File[] files = directory == null ? null : directory.listFiles();
    if (files == null) {
        return;
    }

    for (File file : files) {
        if (name.equals(file.getName())) {
            file.delete();
            return;
        }
    }
}

private String chooseOutputPath() {
    JFileChooser chooser =
        GUITools.buildFileChooser(new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }
    selectDefaultFilter(chooser);

    if (chooser.showSaveDialog(IJ.getInstance()) !=
        JFileChooser.APPROVE_OPTION)
    {
        Macro.abort();
        return null;
    }

    File selected = applySelectedExtension(
        chooser, chooser.getSelectedFile());
    if (!confirmReplacement(chooser, selected)) {
        Macro.abort();
        return null;
    }

    File parent = selected.getParentFile();
    String directory = parent == null
        ? chooser.getCurrentDirectory().getAbsolutePath()
        : parent.getAbsolutePath();
    directory += File.separator;

    OpenDialog.setDefaultDirectory(directory);
    if (Recorder.record) {
        Recorder.recordPath("save", selected.getAbsolutePath());
    }
    return selected.getAbsolutePath();
}

private void selectDefaultFilter(JFileChooser chooser) {
    ExtensionFileFilter firstFilter = null;

    for (FileFilter filter : chooser.getChoosableFileFilters()) {
        if (!(filter instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter extensionFilter =
            (ExtensionFileFilter) filter;
        if (firstFilter == null) {
            firstFilter = extensionFilter;
        }
        if ("ome.tif".equals(extensionFilter.getExtension())) {
            chooser.setFileFilter(extensionFilter);
            return;
        }
    }

    if (firstFilter != null) {
        chooser.setFileFilter(firstFilter);
    }
}

private File applySelectedExtension(
    JFileChooser chooser, File selected)
{
    FileFilter filter = chooser.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return selected;
    }

    String[] extensions =
        ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0 ||
        hasExtension(selected.getName(), extensions))
    {
        return selected;
    }

    return new File(
        selected.getAbsolutePath() + "." + extensions[0]);
}

private boolean hasExtension(String name, String[] extensions) {
    String lowerName = name.toLowerCase();
    for (String extension : extensions) {
        if (lowerName.endsWith("." + extension.toLowerCase())) {
            return true;
        }
    }
    return false;
}

private boolean confirmReplacement(
    JFileChooser chooser, File file)
{
    if (file == null) {
        return false;
    }
    if (!file.exists()) {
        return true;
    }

    int result = JOptionPane.showConfirmDialog(
        chooser,
        "The file " + file.getName() + " already exists. \n" +
            "Would you like to replace it?",
        "Replace?",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE);
    return result == JOptionPane.YES_OPTION;
}

private void applyWindowlessDefaults(ExportOptions options) {
    if (!options.windowless) {
        return;
    }

    options.splitZ = defaultBoolean(options.splitZ, false);
    options.splitC = defaultBoolean(options.splitC, false);
    options.splitT = defaultBoolean(options.splitT, false);
    options.padded = defaultBoolean(options.padded, false);
    options.skipLookupTables =
        defaultBoolean(options.skipLookupTables, false);
}

private Boolean defaultBoolean(Boolean value, boolean defaultValue) {
    return value == null ? Boolean.valueOf(defaultValue) : value;
}

private boolean configureFileSplitting(ExportOptions options) {
    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        options.padded = defaultBoolean(options.padded, false);
        options.skipLookupTables =
            defaultBoolean(options.skipLookupTables, false);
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
    options.skipLookupTables = dialog.getNextBoolean();
    return true;
}

private void exportImage(ExportOptions options)
    throws FormatException, IOException
{
    try (IFormatWriter writer =
        new ImageWriter().getWriter(options.outputPath))
    {
        PixelDescription pixelDescription = describePixels();
        writer.setWriteSequentially(true);

        MetadataContext metadata =
            createMetadata(pixelDescription.pixelType);
        if (metadata == null) {
            return;
        }

        initializeMetadata(
            metadata,
            writer,
            pixelDescription.samplesPerPixel,
            options.windowless);

        ExportDimensions dimensions =
            readDimensions(metadata.store);
        LUT[] lookupTables = readLookupTables(
            metadata.store, pixelDescription.samplesPerPixel);

        String[] outputFiles =
            createOutputFiles(options, metadata.store, dimensions);
        adjustMetadataForSplitFiles(
            writer, metadata.store, options);

        int writerPixelType = getWriterPixelType();
        if (!writer.isSupportedType(writerPixelType)) {
            IJ.error(
                "Pixel type (" +
                FormatTools.getPixelTypeString(writerPixelType) +
                ") not supported by this format.");
            return;
        }

        if (!configureCompression(writer, options) ||
            !prepareOutputFiles(outputFiles, options.windowless))
        {
            return;
        }

        new File(options.outputPath).delete();
        if (options.compression != null) {
            writer.setCompression(options.compression);
        }
        if (Boolean.TRUE.equals(options.saveRoi)) {
            ROIHandler.saveROIs(metadata.store);
        }

        writer.setMetadataRetrieve(metadata.store);
        writePlanes(
            writer,
            options,
            outputFiles,
            dimensions,
            lookupTables,
            writerPixelType,
            metadata.applyCalibrationFunction);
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

private MetadataContext createMetadata(int pixelType) {
    String xml = getOriginalXml();
    OMEXMLService service;
    IMetadata store;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
    }
    catch (DependencyException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    try {
        store = service.createOMEXMLMetadata(xml);
    }
    catch (ServiceException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    if (store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    if (xml == null) {
        store.createRoot();
    }

    removeExistingRois(store);
    selectMatchingSeries(store, pixelType, xml);
    return new MetadataContext(service, store);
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

private void removeExistingRois(IMetadata store) {
    OMEXMLMetadataRoot root =
        (OMEXMLMetadataRoot) store.getRoot();
    if (root == null) {
        return;
    }

    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    store.setRoot(root);
}

private void selectMatchingSeries(
    IMetadata store, int pixelType, String xml)
{
    if (xml == null || store.getImageCount() <= 1) {
        return;
    }

    List<Integer> matchingSeries = new ArrayList<Integer>();
    for (int series = 0;
        series < store.getImageCount();
        series++)
    {
        if (matchesImage(store, series, pixelType)) {
            matchingSeries.add(Integer.valueOf(series));
        }
    }

    int selectedSeries =
        chooseMatchingSeries(store, matchingSeries);
    OMEXMLMetadataRoot root =
        (OMEXMLMetadataRoot) store.getRoot();
    ome.xml.model.Image selectedImage =
        root.getImage(selectedSeries);

    List<ome.xml.model.Image> images = root.copyImageList();
    for (ome.xml.model.Image image : images) {
        if (!image.equals(selectedImage)) {
            root.removeImage(image);
        }
    }
    store.setRoot(root);
}

private boolean matchesImage(
    IMetadata store, int series, int pixelType)
{
    if (store.getPixelsType(series) == null) {
        return false;
    }

    int storedType = FormatTools.pixelTypeFromString(
        store.getPixelsType(series).toString());
    String imageName = store.getImageName(series);
    return storedType == pixelType &&
        imageName != null &&
        imp.getTitle().indexOf(imageName) >= 0;
}

private int chooseMatchingSeries(
    IMetadata store, List<Integer> matches)
{
    if (matches.size() == 1) {
        return matches.get(0).intValue();
    }
    if (matches.size() < 2) {
        return 0;
    }

    for (Integer candidate : matches) {
        String name = store.getImageName(candidate.intValue());
        boolean contained = false;

        for (Integer comparison : matches) {
            if (candidate.equals(comparison)) {
                continue;
            }

            String otherName =
                store.getImageName(comparison.intValue());
            if (otherName != null &&
                name != null &&
                otherName.indexOf(name) >= 0)
            {
                contained = true;
                break;
            }
        }

        if (!contained) {
            return candidate.intValue();
        }
    }
    return 0;
}

private void initializeMetadata(
    MetadataContext metadata,
    IFormatWriter writer,
    int samplesPerPixel,
    boolean windowless)
{
    IMetadata store = metadata.store;
    store.setPixelsSizeX(
        new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(
        new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(
        new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(
        new PositiveInteger(
            samplesPerPixel * imp.getNChannels()),
        0);
    store.setPixelsSizeT(
        new PositiveInteger(imp.getNFrames()), 0);

    removeExtraChannels(metadata);
    ensureMetadataIds(store);
    metadata.applyCalibrationFunction =
        configurePixelType(store, describePixels().pixelType);
    ensureEndianAndDimensionOrder(store);
    configureCalibration(store);
    normalizeStackDimensions(store, windowless);
    populateOriginalMetadata(writer, metadata);
    configureFrameRate(writer);
}

private void removeExtraChannels(MetadataContext metadata) {
    try {
        metadata.service.removeChannels(
            metadata.service.getOMEMetadata(metadata.store),
            0,
            imp.getNChannels());
    }
    catch (ServiceException ignored) {
        // Channels are normalized when channel metadata is configured.
    }
}

private void ensureMetadataIds(IMetadata store) {
    if (store.getImageID(0) == null) {
        store.setImageID(
            MetadataTools.createLSID("Image", 0), 0);
    }
    if (store.getPixelsID(0) == null) {
        store.setPixelsID(
            MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private boolean configurePixelType(
    IMetadata store, int pixelType)
{
    try {
        int originalType = store.getPixelsType(0) == null
            ? -1
            : FormatTools.pixelTypeFromString(
                store.getPixelsType(0).toString());

        if (shouldReplacePixelType(
            store, originalType, pixelType))
        {
            store.setPixelsType(
                PixelType.fromString(
                    FormatTools.getPixelTypeString(pixelType)),
                0);
            return false;
        }

        return FormatTools.isSigned(originalType);
    }
    catch (EnumerationException ignored) {
        return false;
    }
}

private boolean shouldReplacePixelType(
    IMetadata store, int originalType, int newType)
{
    if (originalType == newType) {
        return false;
    }

    return store.getPixelsType(0) == null ||
        !FormatTools.isSigned(originalType) ||
        FormatTools.getBytesPerPixel(originalType) !=
            FormatTools.getBytesPerPixel(newType);
}

private void ensureEndianAndDimensionOrder(IMetadata store) {
    if (store.getPixelsBinDataCount(0) == 0 ||
        store.getPixelsBinDataBigEndian(0, 0) == null)
    {
        store.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
    }

    if (store.getPixelsDimensionOrder(0) != null) {
        return;
    }

    try {
        store.setPixelsDimensionOrder(
            DimensionOrder.fromString(ORDER), 0);
    }
    catch (EnumerationException ignored) {
        // Retain the metadata default.
    }
}

private LUT[] readLookupTables(
    IMetadata store, int samplesPerPixel)
{
    LUT[] lookupTables = new LUT[imp.getNChannels()];

    for (int channel = 0;
        channel < imp.getNChannels();
        channel++)
    {
        if (channel >= store.getChannelCount(0) ||
            store.getChannelID(0, channel) == null)
        {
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
            lookupTables[channel] =
                ((CompositeImage) imp)
                    .getChannelLut(channel + 1);
        }
    }
    return lookupTables;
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

private void normalizeStackDimensions(
    IMetadata store, boolean windowless)
{
    int actualPlanes = imp.getImageStackSize();
    int expectedPlanes =
        imp.getNChannels() *
        imp.getNSlices() *
        imp.getNFrames();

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

    store.setPixelsSizeZ(
        new PositiveInteger(actualPlanes), 0);
    store.setPixelsSizeC(new PositiveInteger(1), 0);
    store.setPixelsSizeT(new PositiveInteger(1), 0);
}

private void populateOriginalMetadata(
    IFormatWriter writer, MetadataContext metadata)
{
    Hashtable<String, Object> values =
        new Hashtable<String, Object>();
    Object info = imp.getProperty("Info");

    if (info != null) {
        String[] lines = info.toString().split("\n");
        for (String line : lines) {
            addOriginalMetadata(writer, values, line);
        }
    }

    try {
        metadata.service.populateOriginalMetadata(
            metadata.service.getOMEMetadata(metadata.store),
            values);
    }
    catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private void addOriginalMetadata(
    IFormatWriter writer,
    Hashtable<String, Object> values,
    String line)
{
    int equalsIndex = line.lastIndexOf("=");
    if (equalsIndex <= 0) {
        return;
    }

    String key =
        line.substring(0, equalsIndex).trim();
    String value =
        line.substring(equalsIndex + 1).trim();
    values.put(key, value);

    if (key.endsWith("BitsPerPixel")) {
        try {
            writer.setValidBitsPerPixel(
                Integer.parseInt(value));
        }
        catch (NumberFormatException ignored) {
            // Ignore malformed original metadata.
        }
    }
}

private void configureFrameRate(IFormatWriter writer) {
    Calibration calibration = imp.getCalibration();
    int rate;

    if (calibration.fps != 0.0) {
        rate = (int) calibration.fps;
    }
    else if (calibration.frameInterval != 0.0 &&
        "sec".equals(calibration.getTimeUnit()))
    {
        rate = (int) (1.0 / calibration.frameInterval);
    }
    else {
        rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
    }

    if (rate > 0) {
        writer.setFramesPerSecond(rate);
    }
}

private ExportDimensions readDimensions(IMetadata store) {
    return new ExportDimensions(
        store.getPixelsSizeZ(0).getValue(),
        store.getPixelsSizeC(0).getValue(),
        store.getPixelsSizeT(0).getValue());
}

private String[] createOutputFiles(
    ExportOptions options,
    IMetadata store,
    ExportDimensions dimensions)
{
    if (!isSplitExport(options)) {
        return new String[] { options.outputPath };
    }

    int fileCount =
        (options.splitZ.booleanValue()
            ? dimensions.sizeZ : 1) *
        (options.splitC.booleanValue()
            ? dimensions.sizeC : 1) *
        (options.splitT.booleanValue()
            ? dimensions.sizeT : 1);

    String[] files = new String[fileCount];
    String[] pathParts =
        splitPathAtExtension(options.outputPath);
    String pattern =
        pathParts[0] +
        (options.splitZ.booleanValue() ? "_Z%z" : "") +
        (options.splitC.booleanValue() ? "_C%c" : "") +
        (options.splitT.booleanValue() ? "_T%t" : "") +
        pathParts[1];

    int nextFile = 0;
    int totalPlanes =
        dimensions.sizeZ *
        dimensions.sizeC *
        dimensions.sizeT;
    int maxT = options.splitT.booleanValue()
        ? dimensions.sizeT : 1;
    int maxZ = options.splitZ.booleanValue()
        ? dimensions.sizeZ : 1;
    int maxC = options.splitC.booleanValue()
        ? dimensions.sizeC : 1;

    for (int t = 0; t < maxT; t++) {
        for (int z = 0; z < maxZ; z++) {
            for (int c = 0; c < maxC; c++) {
                int index = FormatTools.getIndex(
                    ORDER,
                    dimensions.sizeZ,
                    dimensions.sizeC,
                    dimensions.sizeT,
                    totalPlanes,
                    z,
                    c,
                    t);
                files[nextFile++] = FormatTools.getFilename(
                    0,
                    index,
                    store,
                    pattern,
                    options.padded.booleanValue());
            }
        }
    }
    return files;
}

private boolean isSplitExport(ExportOptions options) {
    return options.splitZ.booleanValue() ||
        options.splitC.booleanValue() ||
        options.splitT.booleanValue();
}

private String[] splitPathAtExtension(String path) {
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

private void adjustMetadataForSplitFiles(
    IFormatWriter writer,
    IMetadata store,
    ExportOptions options)
{
    if (writer.getFormat().startsWith("OME")) {
        return;
    }

    if (options.splitZ.booleanValue()) {
        store.setPixelsSizeZ(new PositiveInteger(1), 0);
    }
    if (options.splitC.booleanValue()) {
        store.setPixelsSizeC(new PositiveInteger(1), 0);
    }
    if (options.splitT.booleanValue()) {
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private int getWriterPixelType() {
    ImageProcessor processor =
        imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    BufferedImage bufferedImage = (BufferedImage)
        AWTImageTools.makeBuffered(
            image, processor.getColorModel());

    if (processor instanceof ColorProcessor) {
        return FormatTools.UINT8;
    }
    if (processor instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }
    return AWTImageTools.getPixelType(bufferedImage);
}

private boolean configureCompression(
    IFormatWriter writer, ExportOptions options)
{
    String[] codecs = writer.getCompressionTypes();
    if (codecs == null || codecs.length <= 1 ||
        contains(codecs, options.compression))
    {
        return true;
    }
    if (options.windowless) {
        return true;
    }

    GenericDialog dialog =
        new GenericDialog("Bio-Formats Exporter Options");
    dialog.addChoice(
        "Compression type: ", codecs, codecs[0]);
    dialog.addCheckbox(
        "Export ROIs",
        options.saveRoi == null ||
            options.saveRoi.booleanValue());
    dialog.showDialog();

    if (dialog.wasCanceled()) {
        return false;
    }

    options.saveRoi = dialog.getNextBoolean();
    options.compression = dialog.getNextChoice();
    return true;
}

private boolean contains(String[] values, String expected) {
    if (expected == null) {
        return false;
    }

    for (String value : values) {
        if (expected.equals(value)) {
            return true;
        }
    }
    return false;
}

private boolean prepareOutputFiles(
    String[] outputFiles, boolean windowless)
{
    if (outputFiles.length <= 1 ||
        !anyOutputFileExists(outputFiles))
    {
        return true;
    }

    if (windowless) {
        IJ.error(
            "Some files already exist; delete them and try again.");
        return false;
    }

    int result = JOptionPane.showConfirmDialog(
        null,
        "Some files already exist. \n" +
            "Would you like to replace them?",
        "Replace?",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE);
    if (result != JOptionPane.YES_OPTION) {
        return false;
    }

    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
    return true;
}

private boolean anyOutputFileExists(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            IJ.error(outputFile + " already exists");
            return true;
        }
    }
    return false;
}

private void writePlanes(
    IFormatWriter writer,
    ExportOptions options,
    String[] outputFiles,
    ExportDimensions dimensions,
    LUT[] lookupTables,
    int pixelType,
    boolean applyCalibration)
    throws FormatException, IOException
{
    ImageStack stack = imp.getImageStack();
    int stackSize = imp.getImageStackSize();
    boolean writeStack =
        writer.canDoStacks() && stackSize > 1;
    int start = writeStack
        ? 0
        : imp.getCurrentSlice() - 1;
    int end = writeStack
        ? stackSize
        : start + 1;
    boolean littleEndian = isLittleEndian(writer);
    int coordinateSizeC = dimensions.sizeC;

    writer.setInterleaved(false);
    int[] planeNumbers = new int[outputFiles.length];

    for (int planeIndex = start;
        planeIndex < end;
        planeIndex++)
    {
        reportProgress(writeStack, planeIndex, stackSize);

        ImageProcessor processor = unwrapProcessor(
            stack.getProcessor(planeIndex + 1));
        byte[] bytes = createPlaneBytes(
            processor, littleEndian, applyCalibration);

        if (processor instanceof ColorProcessor &&
            planeIndex == start)
        {
            coordinateSizeC /= 3;
        }

        int fileIndex = getOutputFileIndex(
            planeIndex,
            stackSize,
            writeStack,
            dimensions.sizeZ,
            coordinateSizeC,
            dimensions.sizeT,
            options);

        writer.changeOutputFile(outputFiles[fileIndex]);
        applyLookupTable(
            writer,
            processor,
            planeIndex,
            dimensions.sizeZ,
            coordinateSizeC,
            dimensions.sizeT,
            lookupTables,
            pixelType,
            littleEndian,
            options.skipLookupTables);

        writer.saveBytes(
            planeNumbers[fileIndex]++, bytes);
    }
}

private void reportProgress(
    boolean writeStack, int plane, int stackSize)
{
    if (writeStack) {
        BF.status(
            false,
            "Saving plane " + (plane + 1) +
                "/" + stackSize);
        BF.progress(false, plane, stackSize);
    }
    else {
        BF.status(false, "Saving image");
    }
}

private ImageProcessor unwrapProcessor(
    ImageProcessor processor)
{
    if (processor instanceof RecordedImageProcessor) {
        return ((RecordedImageProcessor) processor).getChild();
    }
    return processor;
}

private byte[] createPlaneBytes(
    ImageProcessor processor,
    boolean littleEndian,
    boolean applyCalibration)
{
    if (processor instanceof ByteProcessor) {
        return createBytePlane(
            processor, applyCalibration);
    }
    if (processor instanceof ShortProcessor) {
        return createShortPlane(
            processor, littleEndian, applyCalibration);
    }
    if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes(
            (float[]) processor.getPixels(),
            littleEndian);
    }
    if (processor instanceof ColorProcessor) {
        return createColorPlane(
            (ColorProcessor) processor);
    }

    throw new IllegalArgumentException(
        "Unsupported processor type: " +
            processor.getClass().getName());
}

private byte[] createBytePlane(
    ImageProcessor processor, boolean applyCalibration)
{
    byte[] pixels = (byte[]) processor.getPixels();
    if (!applyCalibration) {
        return pixels;
    }

    float[] calibration = processor.getCalibrationTable();
    if (calibration == null) {
        return pixels;
    }

    byte[] plane = new byte[pixels.length];
    for (int index = 0; index < pixels.length; index++) {
        plane[index] =
            (byte) calibration[pixels[index] & 0xff];
    }
    return plane;
}

private byte[] createShortPlane(
    ImageProcessor processor,
    boolean littleEndian,
    boolean applyCalibration)
{
    short[] pixels = (short[]) processor.getPixels();
    if (!applyCalibration) {
        return DataTools.shortsToBytes(
            pixels, littleEndian);
    }

    float[] calibration = processor.getCalibrationTable();
    if (calibration == null) {
        return DataTools.shortsToBytes(
            pixels, littleEndian);
    }

    byte[] plane = new byte[pixels.length * 2];
    for (int index = 0; index < pixels.length; index++) {
        short value = (short)
            calibration[pixels[index] & 0xffff];
        DataTools.unpackBytes(
            value,
            plane,
            index * 2,
            2,
            littleEndian);
    }
    return plane;
}

private byte[] createColorPlane(ColorProcessor processor) {
    int planeSize =
        processor.getWidth() * processor.getHeight();
    byte[][] channels = new byte[3][planeSize];
    processor.getRGB(
        channels[0], channels[1], channels[2]);

    byte[] plane = new byte[3 * planeSize];
    System.arraycopy(
        channels[0], 0, plane, 0, planeSize);
    System.arraycopy(
        channels[1], 0, plane, planeSize, planeSize);
    System.arraycopy(
        channels[2], 0, plane, 2 * planeSize, planeSize);
    return plane;
}

private int getOutputFileIndex(
    int plane,
    int stackSize,
    boolean writeStack,
    int sizeZ,
    int sizeC,
    int sizeT,
    ExportOptions options)
{
    if (!writeStack) {
        return 0;
    }

    int[] coordinates = FormatTools.getZCTCoords(
        ORDER,
        sizeZ,
        sizeC,
        sizeT,
        stackSize,
        plane);

    int fileSizeZ = options.splitZ.booleanValue()
        ? sizeZ : 1;
    int fileSizeC = options.splitC.booleanValue()
        ? sizeC : 1;
    int fileSizeT = options.splitT.booleanValue()
        ? sizeT : 1;

    if (!options.splitZ.booleanValue()) {
        coordinates[0] = 0;
    }
    if (!options.splitC.booleanValue()) {
        coordinates[1] = 0;
    }
    if (!options.splitT.booleanValue()) {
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

private boolean isLittleEndian(IFormatWriter writer) {
    Boolean bigEndian =
        writer.getMetadataRetrieve().getPixelsBigEndian(0);
    if (bigEndian != null) {
        return !bigEndian.booleanValue();
    }

    int binDataCount = writer.getMetadataRetrieve()
        .getPixelsBinDataCount(0);
    if (binDataCount > 0) {
        Boolean binDataBigEndian =
            writer.getMetadataRetrieve()
                .getPixelsBinDataBigEndian(0, 0);
        return binDataBigEndian != null &&
            !binDataBigEndian.booleanValue();
    }
    return false;
}

private void applyLookupTable(
    IFormatWriter writer,
    ImageProcessor processor,
    int plane,
    int sizeZ,
    int sizeC,
    int sizeT,
    LUT[] lookupTables,
    int pixelType,
    boolean littleEndian,
    Boolean skipLookupTables)
{
    if (processor.isDefaultLut() ||
        Boolean.TRUE.equals(skipLookupTables))
    {
        return;
    }

    int currentChannel = FormatTools.getZCTCoords(
        ORDER,
        sizeZ,
        sizeC,
        sizeT,
        imp.getStackSize(),
        plane)[1];

    LUT lookupTable =
        currentChannel < lookupTables.length
            ? lookupTables[currentChannel]
            : null;

    if (lookupTable == null) {
        writer.setColorModel(processor.getColorModel());
        return;
    }

    int bytesPerPixel =
        FormatTools.getBytesPerPixel(pixelType);
    if (bytesPerPixel == 1) {
        writer.setColorModel(lookupTable);
    }
    else if (bytesPerPixel == 2) {
        writer.setColorModel(
            create16BitColorModel(
                lookupTable, littleEndian));
    }
}

private Index16ColorModel create16BitColorModel(
    LUT source, boolean littleEndian)
{
    int sourceSize = source.getMapSize();
    byte[][] sourceLookupTable =
        new byte[3][sourceSize];
    source.getReds(sourceLookupTable[0]);
    source.getGreens(sourceLookupTable[1]);
    source.getBlues(sourceLookupTable[2]);

    short[][] expanded = new short[3][65536];
    int bins = expanded[0].length / sourceSize;

    for (int channel = 0;
        channel < expanded.length;
        channel++)
    {
        for (int index = 0;
            index < expanded[channel].length;
            index++)
        {
            int sourceIndex = index / bins;
            expanded[channel][index] = (short)
                ((sourceLookupTable[channel][sourceIndex] *
                    sourceSize) +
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
    private String outputPath;
    private Boolean splitZ;
    private Boolean splitC;
    private Boolean splitT;
    private Boolean padded;
    private Boolean saveRoi;
    private String compression;
    private Boolean skipLookupTables;
    private boolean windowless;
}

private static final class PixelDescription {
    private final int pixelType;
    private final int samplesPerPixel;

    private PixelDescription(
        int pixelType, int samplesPerPixel)
    {
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
    }
}

private static final class MetadataContext {
    private final OMEXMLService service;
    private final IMetadata store;
    private boolean applyCalibrationFunction;

    private MetadataContext(
        OMEXMLService service, IMetadata store)
    {
        this.service = service;
        this.store = store;
    }
}

private static final class ExportDimensions {
    private final int sizeZ;
    private final int sizeC;
    private final int sizeT;

    private ExportDimensions(
        int sizeZ, int sizeC, int sizeT)
    {
        this.sizeZ = sizeZ;
        this.sizeC = sizeC;
        this.sizeT = sizeT;
    }
}