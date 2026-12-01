public void run() {
    ExportOptions options = readOptions();

    if (options.outfile == null) {
        options.outfile = getMacroSavePath();
    }
    if (options.windowless && isBlank(options.outfile)) {
        options.outfile = createWindowlessOutputPath();
    }
    if (isBlank(options.outfile)) {
        options.outfile = chooseOutputPath();
        if (options.outfile == null) {
            return;
        }
    }

    applyWindowlessDefaults(options);
    if (!configureMultipleFiles(options)) {
        return;
    }

    export(options);
}

private ExportOptions readOptions() {
    ExportOptions options = new ExportOptions();
    if (plugin.arg == null) {
        return options;
    }

    String arguments = plugin.arg;
    options.outfile = Macro.getValue(arguments, "outfile", null);
    options.splitZ = getBooleanArgument(arguments, "splitZ", null);
    options.splitC = getBooleanArgument(arguments, "splitC", null);
    options.splitT = getBooleanArgument(arguments, "splitT", null);
    options.padded = getBooleanArgument(arguments, "padded", null);
    options.saveRoi = getBooleanArgument(arguments, "saveRoi", null);
    options.compression = Macro.getValue(arguments, "compression", null);
    options.windowless = getBooleanArgument(arguments, "windowless", Boolean.FALSE);
    options.noLookupTables =
        getBooleanArgument(arguments, "skip_luts", Boolean.FALSE);

    selectImage(Macro.getValue(arguments, "imageid", null));
    plugin.arg = null;
    return options;
}

private Boolean getBooleanArgument(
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
        ImagePlus selected = WindowManager.getImage(Integer.parseInt(imageId));
        if (selected != null) {
            imp = selected;
        }
    }
    catch (NumberFormatException ignored) {
        // Use the current image.
    }
}

private String getMacroSavePath() {
    String options = Macro.getOptions();
    return options == null ? null : Macro.getValue(options, "save", null);
}

private String createWindowlessOutputPath() {
    File temporaryFile = null;
    try {
        String baseName = removeExtension(imp.getTitle());
        String outputName = baseName + ".ome.tif";
        temporaryFile = File.createTempFile(baseName, ".ome.tif");

        File parent = temporaryFile.getParentFile();
        deleteNamedFile(parent, outputName);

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

private void deleteNamedFile(File directory, String name) {
    File[] files = directory == null ? null : directory.listFiles();
    if (files == null) {
        return;
    }

    for (File file : files) {
        if (file.getName().equals(name)) {
            file.delete();
            return;
        }
    }
}

private String chooseOutputPath() {
    JFileChooser chooser = GUITools.buildFileChooser(new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }
    selectDefaultOmeTiffFilter(chooser);

    if (chooser.showSaveDialog(IJ.getInstance()) != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }

    File selected = addSelectedExtension(chooser, chooser.getSelectedFile());
    if (selected == null || !confirmReplacement(chooser, selected)) {
        Macro.abort();
        return null;
    }

    File parent = selected.getParentFile();
    String directory = parent == null
        ? chooser.getCurrentDirectory().getPath() + File.separator
        : parent.getAbsolutePath() + File.separator;

    OpenDialog.setDefaultDirectory(directory);
    if (Recorder.record) {
        Recorder.recordPath("save", selected.getAbsolutePath());
    }
    return selected.getAbsolutePath();
}

private void selectDefaultOmeTiffFilter(JFileChooser chooser) {
    FileFilter defaultFilter = null;
    FileFilter[] filters = chooser.getChoosableFileFilters();

    for (int i = 0; i < filters.length; i++) {
        if (!(filters[i] instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter filter = (ExtensionFileFilter) filters[i];
        if (defaultFilter == null) {
            defaultFilter = filter;
        }
        if ("ome.tif".equals(filter.getExtension())) {
            defaultFilter = filter;
            break;
        }
    }

    if (defaultFilter != null) {
        chooser.setFileFilter(defaultFilter);
    }
}

private File addSelectedExtension(JFileChooser chooser, File selected) {
    FileFilter selectedFilter = chooser.getFileFilter();
    if (!(selectedFilter instanceof ExtensionFileFilter)) {
        return selected;
    }

    String[] extensions =
        ((ExtensionFileFilter) selectedFilter).getExtensions();
    if (extensions.length == 0 || hasExtension(selected.getName(), extensions)) {
        return selected;
    }
    return new File(selected.getAbsolutePath() + "." + extensions[0]);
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

private boolean confirmReplacement(JFileChooser chooser, File file) {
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
    return result == JOptionPane.OK_OPTION;
}

private void applyWindowlessDefaults(ExportOptions options) {
    if (!options.windowless) {
        return;
    }

    if (options.splitZ == null) {
        options.splitZ = Boolean.FALSE;
    }
    if (options.splitC == null) {
        options.splitC = Boolean.FALSE;
    }
    if (options.splitT == null) {
        options.splitT = Boolean.FALSE;
    }
    if (options.padded == null) {
        options.padded = Boolean.FALSE;
    }
    if (options.noLookupTables == null) {
        options.noLookupTables = Boolean.FALSE;
    }
}

private boolean configureMultipleFiles(ExportOptions options) {
    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        if (options.padded == null) {
            options.padded = Boolean.FALSE;
        }
        if (options.noLookupTables == null) {
            options.noLookupTables = Boolean.FALSE;
        }
        return true;
    }

    GenericDialog dialog =
        new GenericDialog("Bio-Formats Exporter - Multiple Files");
    dialog.addCheckbox("Write_each_Z_section to a separate file", false);
    dialog.addCheckbox("Write_each_timepoint to a separate file", false);
    dialog.addCheckbox("Write_each_channel to a separate file", false);
    dialog.addCheckbox("Use zero padding for filename indexes", false);
    dialog.addCheckbox("Do_not_save_lookup_tables", false);

    Vector checkboxes = dialog.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);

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

private void export(ExportOptions options) {
    try (IFormatWriter writer =
        new ImageWriter().getWriter(options.outfile))
    {
        PixelDescription pixels = describePixels();
        writer.setWriteSequentially(true);

        MetadataContext metadata =
            createMetadata(writer, pixels.pixelType, pixels.samplesPerPixel);
        if (metadata == null) {
            return;
        }

        ExportDimensions dimensions =
            prepareDimensions(metadata.store, options, pixels.samplesPerPixel);
        LUT[] luts = configureChannels(
            metadata.store, pixels.samplesPerPixel);
        configureCalibration(metadata.store);
        normalizeStackDimensions(metadata.store, options.windowless);
        populateOriginalMetadata(writer, metadata);
        configureFrameRate(writer);

        dimensions.refresh(metadata.store);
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

        if (!configureCompression(writer, options)) {
            return;
        }
        if (!prepareOutputFiles(outputFiles, options.windowless)) {
            return;
        }

        new File(options.outfile).delete();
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
            luts,
            writerPixelType,
            metadata.applyCalibrationFunction);
    }
    catch (FormatException | IOException exception) {
        WindowTools.reportException(exception);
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
    IFormatWriter writer, int pixelType, int samplesPerPixel)
{
    OMEXMLService service;
    IMetadata store;

    try {
        service = new ServiceFactory().getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(getOriginalXml());
    }
    catch (DependencyException | ServiceException exception) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    if (store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    String xml = getOriginalXml();
    if (xml == null) {
        store.createRoot();
    }

    removeExistingRois(store);
    selectMatchingSeries(store, pixelType, imp.getTitle(), xml);
    initializePixels(store, samplesPerPixel);

    try {
        service.removeChannels(
            service.getOMEMetadata(store), 0, imp.getNChannels());
    }
    catch (ServiceException ignored) {
        // Existing channels will be normalized below.
    }

    ensureMetadataIds(store);
    boolean applyCalibration =
        configurePixelType(store, pixelType);
    ensureEndianAndDimensionOrder(store);

    return new MetadataContext(service, store, applyCalibration);
}

private String getOriginalXml() {
    FileInfo fileInfo = imp.getOriginalFileInfo();
    if (fileInfo == null ||
        fileInfo.description == null ||
        fileInfo.description.indexOf("xml") < 0)
    {
        return null;
    }
    return fileInfo.description;
}

private void removeExistingRois(IMetadata store) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    store.setRoot(root);
}

private void selectMatchingSeries(
    IMetadata store, int pixelType, String title, String xml)
{
    if (xml == null || store.getImageCount() <= 1) {
        return;
    }

    List<Integer> matches = new ArrayList<Integer>();
    for (int series = 0; series < store.getImageCount(); series++) {
        if (isMatchingSeries(store, series, pixelType, title)) {
            matches.add(series);
        }
    }

    int selectedSeries = chooseBestSeries(store, matches);
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    ome.xml.model.Image selectedImage = root.getImage(selectedSeries);

    for (ome.xml.model.Image image : root.copyImageList()) {
        if (!image.equals(selectedImage)) {
            root.removeImage(image);
        }
    }
    store.setRoot(root);
}

private boolean isMatchingSeries(
    IMetadata store, int series, int pixelType, String title)
{
    if (store.getPixelsType(series) == null) {
        return false;
    }

    int seriesType = FormatTools.pixelTypeFromString(
        store.getPixelsType(series).toString());
    String imageName = store.getImageName(series);
    return seriesType == pixelType &&
        imageName != null &&
        title.indexOf(imageName) >= 0;
}

private int chooseBestSeries(
    IMetadata store, List<Integer> matchingSeries)
{
    if (matchingSeries.size() == 1) {
        return matchingSeries.get(0);
    }
    if (matchingSeries.size() < 2) {
        return 0;
    }

    for (Integer candidate : matchingSeries) {
        String candidateName = store.getImageName(candidate);
        boolean containedByAnotherName = false;

        for (Integer comparison : matchingSeries) {
            if (!candidate.equals(comparison)) {
                String comparisonName = store.getImageName(comparison);
                if (comparisonName != null &&
                    comparisonName.indexOf(candidateName) >= 0)
                {
                    containedByAnotherName = true;
                    break;
                }
            }
        }

        if (!containedByAnotherName) {
            return candidate;
        }
    }
    return 0;
}

private void initializePixels(IMetadata store, int samplesPerPixel) {
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(
        new PositiveInteger(samplesPerPixel * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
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
        int originalType = store.getPixelsType(0) == null
            ? -1
            : FormatTools.pixelTypeFromString(
                store.getPixelsType(0).toString());

        if (shouldReplacePixelType(store, originalType, pixelType)) {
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
    if (newType == originalType) {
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
        // Keep the metadata default.
    }
}

private LUT[] configureChannels(
    IMetadata store, int samplesPerPixel)
{
    LUT[] luts = new LUT[imp.getNChannels()];

    for (int channel = 0; channel < imp.getNChannels(); channel++) {
        if (channel >= store.getChannelCount(0) ||
            store.getChannelID(0, channel) == null)
        {
            store.setChannelID(
                MetadataTools.createLSID("Channel", 0, channel),
                0,
                channel);
        }

        store.setChannelSamplesPerPixel(
            new PositiveInteger(samplesPerPixel), 0, channel);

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
            calibration.pixelWidth, calibration.getXUnit()),
        0);
    store.setPixelsPhysicalSizeY(
        FormatTools.getPhysicalSizeY(
            calibration.pixelHeight, calibration.getYUnit()),
        0);
    store.setPixelsPhysicalSizeZ(
        FormatTools.getPhysicalSizeZ(
            calibration.pixelDepth, calibration.getZUnit()),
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
    int expectedPlanes =
        imp.getNChannels() * imp.getNSlices() * imp.getNFrames();
    int actualPlanes = imp.getImageStackSize();

    if (actualPlanes == expectedPlanes) {
        return;
    }

    if (!windowless) {
        IJ.showMessageWithCancel(
            "Bio-Formats Exporter Warning",
            "The number of planes in the stack (" + actualPlanes +
                ") does not match the number of expected planes (" +
                expectedPlanes + ")." +
                "\nIf you select 'OK', only " + actualPlanes +
                " planes will be exported. If you wish to export all of the " +
                "planes,\nselect 'Cancel' and convert the Image5D window " +
                "to a stack.");
    }

    store.setPixelsSizeZ(new PositiveInteger(actualPlanes), 0);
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
        for (String line : info.toString().split("\n")) {
            addOriginalMetadataLine(writer, values, line);
        }
    }

    try {
        metadata.service.populateOriginalMetadata(
            metadata.service.getOMEMetadata(metadata.store), values);
    }
    catch (ServiceException exception) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(exception));
    }
}

private void addOriginalMetadataLine(
    IFormatWriter writer,
    Hashtable<String, Object> metadata,
    String line)
{
    int equals = line.lastIndexOf("=");
    if (equals <= 0) {
        return;
    }

    String key = line.substring(0, equals).trim();
    String value = line.substring(equals + 1).trim();
    metadata.put(key, value);

    if (key.endsWith("BitsPerPixel")) {
        try {
            writer.setValidBitsPerPixel(Integer.parseInt(value));
        }
        catch (NumberFormatException ignored) {
            // Ignore malformed metadata.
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

private ExportDimensions prepareDimensions(
    IMetadata store,
    ExportOptions options,
    int samplesPerPixel)
{
    return new ExportDimensions(
        store.getPixelsSizeZ(0).getValue(),
        store.getPixelsSizeC(0).getValue(),
        store.getPixelsSizeT(0).getValue(),
        samplesPerPixel);
}

private String[] createOutputFiles(
    ExportOptions options,
    IMetadata store,
    ExportDimensions dimensions)
{
    if (!options.splitZ && !options.splitC && !options.splitT) {
        return new String[] { options.outfile };
    }

    int fileCount =
        (options.splitZ ? dimensions.sizeZ : 1) *
        (options.splitC ? dimensions.sizeC : 1) *
        (options.splitT ? dimensions.sizeT : 1);

    String[] outputFiles = new String[fileCount];
    String[] pathParts = splitPathAtExtension(options.outfile);
    String pattern =
        pathParts[0] +
        (options.splitZ ? "_Z%z" : "") +
        (options.splitC ? "_C%c" : "") +
        (options.splitT ? "_T%t" : "") +
        pathParts[1];

    int nextFile = 0;
    int totalPlanes =
        dimensions.sizeZ * dimensions.sizeC * dimensions.sizeT;

    for (int t = 0; t < (options.splitT ? dimensions.sizeT : 1); t++) {
        for (int z = 0; z < (options.splitZ ? dimensions.sizeZ : 1); z++) {
            for (int c = 0;
                c < (options.splitC ? dimensions.sizeC : 1);
                c++)
            {
                int index = FormatTools.getIndex(
                    ORDER,
                    dimensions.sizeZ,
                    dimensions.sizeC,
                    dimensions.sizeT,
                    totalPlanes,
                    z,
                    c,
                    t);
                outputFiles[nextFile++] = FormatTools.getFilename(
                    0,
                    index,
                    store,
                    pattern,
                    Boolean.TRUE.equals(options.padded));
            }
        }
    }
    return outputFiles;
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
    ImageProcessor processor = imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    BufferedImage buffered = (BufferedImage)
        AWTImageTools.makeBuffered(image, processor.getColorModel());

    if (processor instanceof ColorProcessor) {
        return FormatTools.UINT8;
    }
    if (processor instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }
    return AWTImageTools.getPixelType(buffered);
}

private boolean configureCompression(
    IFormatWriter writer, ExportOptions options)
{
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
        options.saveRoi == null || options.saveRoi.booleanValue());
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
        if (value.equals(expected)) {
            return true;
        }
    }
    return false;
}

private boolean prepareOutputFiles(
    String[] outputFiles, boolean windowless)
{
    if (outputFiles.length <= 1 || !anyFileExists(outputFiles)) {
        return true;
    }

    if (windowless) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }

    int result = JOptionPane.showConfirmDialog(
        null,
        "Some files already exist. \nWould you like to replace them?",
        "Replace?",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE);
    if (result != JOptionPane.OK_OPTION) {
        return false;
    }

    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
    return true;
}

private boolean anyFileExists(String[] outputFiles) {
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
    LUT[] luts,
    int pixelType,
    boolean applyCalibrationFunction)
    throws FormatException, IOException
{
    ImageStack stack = imp.getImageStack();
    int stackSize = imp.getImageStackSize();
    boolean writeStack = writer.canDoStacks() && stackSize > 1;
    int start = writeStack ? 0 : imp.getCurrentSlice() - 1;
    int end = writeStack ? stackSize : start + 1;
    boolean littleEndian = isLittleEndian(writer);

    writer.setInterleaved(false);
    int[] planeNumbers = new int[outputFiles.length];
    int coordinateSizeC = dimensions.sizeC;

    for (int index = start; index < end; index++) {
        reportProgress(writeStack, index, stackSize);

        ImageProcessor processor =
            unwrapProcessor(stack.getProcessor(index + 1));
        byte[] plane = getPlaneBytes(
            processor, littleEndian, applyCalibrationFunction);

        if (processor instanceof ColorProcessor && index == start) {
            coordinateSizeC /= 3;
        }

        int fileIndex = getOutputFileIndex(
            index,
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
            index,
            dimensions,
            coordinateSizeC,
            luts,
            pixelType,
            littleEndian,
            options.noLookupTables);

        writer.saveBytes(planeNumbers[fileIndex]++, plane);
    }
}

private void reportProgress(
    boolean writeStack, int index, int stackSize)
{
    if (writeStack) {
        BF.status(
            false,
            "Saving plane " + (index + 1) + "/" + stackSize);
        BF.progress(false, index, stackSize);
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

private byte[] getPlaneBytes(
    ImageProcessor processor,
    boolean littleEndian,
    boolean applyCalibrationFunction)
{
    if (processor instanceof ByteProcessor) {
        return getBytePlane(processor, applyCalibrationFunction);
    }
    if (processor instanceof ShortProcessor) {
        return getShortPlane(
            processor, littleEndian, applyCalibrationFunction);
    }
    if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes(
            (float[]) processor.getPixels(), littleEndian);
    }
    if (processor instanceof ColorProcessor) {
        return getColorPlane((ColorProcessor) processor);
    }

    throw new IllegalArgumentException(
        "Unsupported processor type: " +
            processor.getClass().getName());
}

private byte[] getBytePlane(
    ImageProcessor processor, boolean applyCalibrationFunction)
{
    byte[] pixels = (byte[]) processor.getPixels();
    if (!applyCalibrationFunction) {
        return pixels;
    }

    byte[] calibrated = new byte[pixels.length];
    float[] table = processor.getCalibrationTable();
    if (table == null) {
        return pixels;
    }

    for (int pixel = 0; pixel < pixels.length; pixel++) {
        calibrated[pixel] =
            (byte) table[pixels[pixel] & 0xff];
    }
    return calibrated;
}

private byte[] getShortPlane(
    ImageProcessor processor,
    boolean littleEndian,
    boolean applyCalibrationFunction)
{
    short[] pixels = (short[]) processor.getPixels();
    if (!applyCalibrationFunction) {
        return DataTools.shortsToBytes(pixels, littleEndian);
    }

    float[] table = processor.getCalibrationTable();
    if (table == null) {
        return DataTools.shortsToBytes(pixels, littleEndian);
    }

    byte[] calibrated = new byte[pixels.length * 2];
    for (int pixel = 0; pixel < pixels.length; pixel++) {
        short value =
            (short) table[pixels[pixel] & 0xffff];
        DataTools.unpackBytes(
            value, calibrated, pixel * 2, 2, littleEndian);
    }
    return calibrated;
}

private byte[] getColorPlane(ColorProcessor processor) {
    int planeSize = processor.getWidth() * processor.getHeight();
    byte[][] channels = new byte[3][planeSize];
    processor.getRGB(channels[0], channels[1], channels[2]);

    byte[] plane = new byte[3 * planeSize];
    System.arraycopy(channels[0], 0, plane, 0, planeSize);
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
        ORDER, sizeZ, sizeC, sizeT, stackSize, plane);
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

private boolean isLittleEndian(IFormatWriter writer) {
    Boolean bigEndian =
        writer.getMetadataRetrieve().getPixelsBigEndian(0);
    if (bigEndian != null) {
        return !bigEndian.booleanValue();
    }

    if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) > 0) {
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
    ExportDimensions dimensions,
    int sizeC,
    LUT[] luts,
    int pixelType,
    boolean littleEndian,
    Boolean noLookupTables)
{
    if (processor.isDefaultLut() ||
        Boolean.TRUE.equals(noLookupTables))
    {
        return;
    }

    int currentChannel = FormatTools.getZCTCoords(
        ORDER,
        dimensions.sizeZ,
        sizeC,
        dimensions.sizeT,
        imp.getStackSize(),
        plane)[1];

    LUT lut = currentChannel < luts.length
        ? luts[currentChannel]
        : null;
    if (lut == null) {
        writer.setColorModel(processor.getColorModel());
        return;
    }

    int bytesPerPixel = FormatTools.getBytesPerPixel(pixelType);
    if (bytesPerPixel == 1) {
        writer.setColorModel(lut);
    }
    else if (bytesPerPixel == 2) {
        writer.setColorModel(
            create16BitColorModel(lut, littleEndian));
    }
}

private Index16ColorModel create16BitColorModel(
    LUT source, boolean littleEndian)
{
    int sourceSize = source.getMapSize();
    byte[][] sourceLut = new byte[3][sourceSize];
    source.getReds(sourceLut[0]);
    source.getGreens(sourceLut[1]);
    source.getBlues(sourceLut[2]);

    short[][] expanded = new short[3][65536];
    int bins = expanded[0].length / sourceSize;

    for (int channel = 0; channel < expanded.length; channel++) {
        for (int index = 0;
            index < expanded[channel].length;
            index++)
        {
            int sourceIndex = index / bins;
            expanded[channel][index] = (short)
                ((sourceLut[channel][sourceIndex] * sourceSize) +
                    (index % bins));
        }
    }

    return new Index16ColorModel(
        16, expanded[0].length, expanded, littleEndian);
}

private boolean isBlank(String value) {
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

private static final class PixelDescription {
    private final int pixelType;
    private final int samplesPerPixel;

    private PixelDescription(int pixelType, int samplesPerPixel) {
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
    }
}

private static final class MetadataContext {
    private final OMEXMLService service;
    private final IMetadata store;
    private final boolean applyCalibrationFunction;

    private MetadataContext(
        OMEXMLService service,
        IMetadata store,
        boolean applyCalibrationFunction)
    {
        this.service = service;
        this.store = store;
        this.applyCalibrationFunction = applyCalibrationFunction;
    }
}

private static final class ExportDimensions {
    private int sizeZ;
    private int sizeC;
    private int sizeT;
    private final int samplesPerPixel;

    private ExportDimensions(
        int sizeZ, int sizeC, int sizeT, int samplesPerPixel)
    {
        this.sizeZ = sizeZ;
        this.sizeC = sizeC;
        this.sizeT = sizeT;
        this.samplesPerPixel = samplesPerPixel;
    }

    private void refresh(IMetadata store) {
        sizeZ = store.getPixelsSizeZ(0).getValue();
        sizeC = store.getPixelsSizeC(0).getValue();
        sizeT = store.getPixelsSizeT(0).getValue();
    }
}