public void run() {
    ExportOptions options = parseOptions();
    if (options.outputPath == null) {
        options.outputPath = getMacroOutputPath();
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
    if (!configureSplitting(options)) {
        return;
    }

    try {
        export(options);
    }
    catch (FormatException e) {
        WindowTools.reportException(e);
    }
    catch (IOException e) {
        WindowTools.reportException(e);
    }
}

private ExportOptions parseOptions() {
    ExportOptions options = new ExportOptions();
    options.windowless = false;

    if (plugin.arg == null) {
        return options;
    }

    String arguments = plugin.arg;
    options.outputPath = Macro.getValue(arguments, "outfile", null);
    options.splitZ = getBoolean(arguments, "splitZ", null);
    options.splitC = getBoolean(arguments, "splitC", null);
    options.splitT = getBoolean(arguments, "splitT", null);
    options.padded = getBoolean(arguments, "padded", null);
    options.saveRoi = getBoolean(arguments, "saveRoi", null);
    options.compression = Macro.getValue(arguments, "compression", null);
    options.windowless = Boolean.TRUE.equals(
        getBoolean(arguments, "windowless", Boolean.FALSE));
    options.skipLookupTables = getBoolean(
        arguments, "skip_luts", Boolean.FALSE);

    selectImage(Macro.getValue(arguments, "imageid", null));
    plugin.arg = null;
    return options;
}

private Boolean getBoolean(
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
        ImagePlus selected = WindowManager.getImage(
            Integer.parseInt(imageId));
        if (selected != null) {
            imp = selected;
        }
    }
    catch (NumberFormatException ignored) {
        // Keep the current image.
    }
}

private String getMacroOutputPath() {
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
        deleteExistingFile(parent, outputName);

        String outputPath = new File(parent, outputName).getAbsolutePath();
        if (Recorder.record) {
            Recorder.recordPath("outputfile", outputPath);
        }
        IJ.log("exporter outputfile " + outputPath);
        return outputPath;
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

private void deleteExistingFile(File directory, String name) {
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
    JFileChooser chooser = GUITools.buildFileChooser(
        new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }
    selectDefaultFileFilter(chooser);

    if (chooser.showSaveDialog(IJ.getInstance()) !=
        JFileChooser.APPROVE_OPTION)
    {
        Macro.abort();
        return null;
    }

    File selectedFile = addSelectedExtension(
        chooser, chooser.getSelectedFile());
    if (!confirmReplacement(chooser, selectedFile)) {
        Macro.abort();
        return null;
    }

    File parent = selectedFile.getParentFile();
    String directory = parent == null
        ? chooser.getCurrentDirectory().getAbsolutePath()
        : parent.getAbsolutePath();
    directory += File.separator;

    OpenDialog.setDefaultDirectory(directory);
    if (Recorder.record) {
        Recorder.recordPath("save", selectedFile.getAbsolutePath());
    }
    return selectedFile.getAbsolutePath();
}

private void selectDefaultFileFilter(JFileChooser chooser) {
    ExtensionFileFilter fallback = null;

    for (FileFilter filter : chooser.getChoosableFileFilters()) {
        if (!(filter instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter extensionFilter =
            (ExtensionFileFilter) filter;
        if (fallback == null) {
            fallback = extensionFilter;
        }
        if ("ome.tif".equals(extensionFilter.getExtension())) {
            chooser.setFileFilter(extensionFilter);
            return;
        }
    }

    if (fallback != null) {
        chooser.setFileFilter(fallback);
    }
}

private File addSelectedExtension(
    JFileChooser chooser, File selectedFile)
{
    FileFilter filter = chooser.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return selectedFile;
    }

    String[] extensions =
        ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0 ||
        hasKnownExtension(selectedFile.getName(), extensions))
    {
        return selectedFile;
    }

    return new File(
        selectedFile.getAbsolutePath() + "." + extensions[0]);
}

private boolean hasKnownExtension(
    String fileName, String[] extensions)
{
    String lowerName = fileName.toLowerCase();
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

    options.splitZ = valueOrDefault(options.splitZ, false);
    options.splitC = valueOrDefault(options.splitC, false);
    options.splitT = valueOrDefault(options.splitT, false);
    options.padded = valueOrDefault(options.padded, false);
    options.skipLookupTables =
        valueOrDefault(options.skipLookupTables, false);
}

private Boolean valueOrDefault(Boolean value, boolean defaultValue) {
    return value == null ? Boolean.valueOf(defaultValue) : value;
}

private boolean configureSplitting(ExportOptions options) {
    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        options.padded = valueOrDefault(options.padded, false);
        options.skipLookupTables =
            valueOrDefault(options.skipLookupTables, false);
        return true;
    }

    GenericDialog dialog = new GenericDialog(
        "Bio-Formats Exporter - Multiple Files");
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

    options.splitZ = Boolean.valueOf(dialog.getNextBoolean());
    options.splitT = Boolean.valueOf(dialog.getNextBoolean());
    options.splitC = Boolean.valueOf(dialog.getNextBoolean());
    options.padded = Boolean.valueOf(dialog.getNextBoolean());
    options.skipLookupTables =
        Boolean.valueOf(dialog.getNextBoolean());
    return true;
}

private void export(ExportOptions options)
    throws FormatException, IOException
{
    try (IFormatWriter writer =
        new ImageWriter().getWriter(options.outputPath))
    {
        PixelInfo pixels = getPixelInfo();
        writer.setWriteSequentially(true);

        MetadataContext metadata = createMetadata(pixels.pixelType);
        if (metadata == null) {
            return;
        }

        initializeMetadata(
            metadata, writer, pixels, options.windowless);

        ExportDimensions dimensions =
            getDimensions(metadata.store);
        LUT[] lookupTables = configureChannels(
            metadata.store, pixels.samplesPerPixel);

        String[] outputFiles = createOutputFiles(
            options, metadata.store, dimensions);
        adjustSplitMetadata(writer, metadata.store, options);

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
            metadata.applyCalibration);
    }
}

private PixelInfo getPixelInfo() {
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            return new PixelInfo(FormatTools.UINT8, 1);
        case ImagePlus.COLOR_RGB:
            return new PixelInfo(FormatTools.UINT8, 3);
        case ImagePlus.GRAY16:
            return new PixelInfo(FormatTools.UINT16, 1);
        case ImagePlus.GRAY32:
            return new PixelInfo(FormatTools.FLOAT, 1);
        default:
            return new PixelInfo(FormatTools.UINT8, 1);
    }
}

private MetadataContext createMetadata(int pixelType) {
    String xml = getOriginalXml();

    try {
        ServiceFactory factory = new ServiceFactory();
        OMEXMLService service =
            factory.getInstance(OMEXMLService.class);
        IMetadata store = service.createOMEXMLMetadata(xml);

        if (store == null) {
            IJ.error("OME-XML Java library not found.");
            return null;
        }
        if (xml == null) {
            store.createRoot();
        }

        removeRois(store);
        selectSeries(store, pixelType, xml);
        return new MetadataContext(service, store);
    }
    catch (DependencyException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
    catch (ServiceException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }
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

private void removeRois(IMetadata store) {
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

private void selectSeries(
    IMetadata store, int pixelType, String xml)
{
    if (xml == null || store.getImageCount() <= 1) {
        return;
    }

    List<Integer> matches = new ArrayList<Integer>();
    for (int series = 0; series < store.getImageCount(); series++) {
        if (matchesSeries(store, series, pixelType)) {
            matches.add(Integer.valueOf(series));
        }
    }

    int selectedSeries = chooseSeries(store, matches);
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

private boolean matchesSeries(
    IMetadata store, int series, int pixelType)
{
    if (store.getPixelsType(series) == null) {
        return false;
    }

    String imageName = store.getImageName(series);
    int storedType = FormatTools.pixelTypeFromString(
        store.getPixelsType(series).toString());
    return storedType == pixelType &&
        imageName != null &&
        imp.getTitle().indexOf(imageName) >= 0;
}

private int chooseSeries(
    IMetadata store, List<Integer> matches)
{
    if (matches.size() == 1) {
        return matches.get(0).intValue();
    }
    if (matches.size() < 2) {
        return 0;
    }

    for (Integer candidate : matches) {
        String candidateName =
            store.getImageName(candidate.intValue());
        if (!isContainedInAnotherName(
            store, matches, candidate, candidateName))
        {
            return candidate.intValue();
        }
    }
    return 0;
}

private boolean isContainedInAnotherName(
    IMetadata store,
    List<Integer> matches,
    Integer candidate,
    String candidateName)
{
    if (candidateName == null) {
        return true;
    }

    for (Integer comparison : matches) {
        if (candidate.equals(comparison)) {
            continue;
        }

        String otherName =
            store.getImageName(comparison.intValue());
        if (otherName != null &&
            otherName.indexOf(candidateName) >= 0)
        {
            return true;
        }
    }
    return false;
}

private void initializeMetadata(
    MetadataContext metadata,
    IFormatWriter writer,
    PixelInfo pixels,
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
            pixels.samplesPerPixel * imp.getNChannels()),
        0);
    store.setPixelsSizeT(
        new PositiveInteger(imp.getNFrames()), 0);

    removeExtraChannels(metadata);
    ensureIds(store);
    metadata.applyCalibration =
        configurePixelType(store, pixels.pixelType);
    ensureEndianAndOrder(store);
    configureCalibration(store);
    normalizeDimensions(store, windowless);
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
        // Channel metadata is normalized later.
    }
}

private void ensureIds(IMetadata store) {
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
    IMetadata store, int newType)
{
    try {
        int originalType = store.getPixelsType(0) == null
            ? -1
            : FormatTools.pixelTypeFromString(
                store.getPixelsType(0).toString());

        if (shouldReplacePixelType(
            store, originalType, newType))
        {
            store.setPixelsType(
                PixelType.fromString(
                    FormatTools.getPixelTypeString(newType)),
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

private void ensureEndianAndOrder(IMetadata store) {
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

private void normalizeDimensions(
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
        for (String line : info.toString().split("\n")) {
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
    int separator = line.lastIndexOf("=");
    if (separator <= 0) {
        return;
    }

    String key = line.substring(0, separator).trim();
    String value = line.substring(separator + 1).trim();
    values.put(key, value);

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

private ExportDimensions getDimensions(IMetadata store) {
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

    int maxZ = Boolean.TRUE.equals(options.splitZ)
        ? dimensions.sizeZ : 1;
    int maxC = Boolean.TRUE.equals(options.splitC)
        ? dimensions.sizeC : 1;
    int maxT = Boolean.TRUE.equals(options.splitT)
        ? dimensions.sizeT : 1;

    String[] files = new String[maxZ * maxC * maxT];
    String[] pathParts = splitExtension(options.outputPath);
    String pattern =
        pathParts[0] +
        (Boolean.TRUE.equals(options.splitZ) ? "_Z%z" : "") +
        (Boolean.TRUE.equals(options.splitC) ? "_C%c" : "") +
        (Boolean.TRUE.equals(options.splitT) ? "_T%t" : "") +
        pathParts[1];

    int totalPlanes =
        dimensions.sizeZ *
        dimensions.sizeC *
        dimensions.sizeT;
    int nextFile = 0;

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
                    Boolean.TRUE.equals(options.padded));
            }
        }
    }
    return files;
}

private boolean isSplitExport(ExportOptions options) {
    return Boolean.TRUE.equals(options.splitZ) ||
        Boolean.TRUE.equals(options.splitC) ||
        Boolean.TRUE.equals(options.splitT);
}

private String[] splitExtension(String path) {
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

private void adjustSplitMetadata(
    IFormatWriter writer,
    IMetadata store,
    ExportOptions options)
{
    if (writer.getFormat().startsWith("OME")) {
        return;
    }

    if (Boolean.TRUE.equals(options.splitZ)) {
        store.setPixelsSizeZ(new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitC)) {
        store.setPixelsSizeC(new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitT)) {
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private int getWriterPixelType() {
    ImageProcessor processor =
        imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    BufferedImage bufferedImage =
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
    dialog.addChoice("Compression type: ", codecs, codecs[0]);
    dialog.addCheckbox(
        "Export ROIs",
        options.saveRoi == null ||
            options.saveRoi.booleanValue());
    dialog.showDialog();

    if (dialog.wasCanceled()) {
        return false;
    }

    options.saveRoi = Boolean.valueOf(dialog.getNextBoolean());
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
    if (outputFiles.length <= 1) {
        return true;
    }

    String existingFile = findExistingFile(outputFiles);
    if (existingFile == null) {
        return true;
    }

    IJ.error(existingFile + " already exists");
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

private String findExistingFile(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            return outputFile;
        }
    }
    return null;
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
    int[] planeNumbers = new int[outputFiles.length];

    writer.setInterleaved(false);

    for (int planeIndex = start;
        planeIndex < end;
        planeIndex++)
    {
        reportProgress(writeStack, planeIndex, stackSize);

        ImageProcessor processor = unwrapProcessor(
            stack.getProcessor(planeIndex + 1));
        byte[] plane = createPlane(
            processor, littleEndian, applyCalibration);

        if (processor instanceof ColorProcessor &&
            planeIndex == start)
        {
            coordinateSizeC /= 3;
        }

        int fileIndex = getFileIndex(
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

        writer.saveBytes(planeNumbers[fileIndex]++, plane);
    }
}

private void reportProgress(
    boolean writeStack, int plane, int stackSize)
{
    if (writeStack) {
        BF.status(
            false,
            "Saving plane " + (plane + 1) + "/" + stackSize);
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

private byte[] createPlane(
    ImageProcessor processor,
    boolean littleEndian,
    boolean applyCalibration)
{
    if (processor instanceof ByteProcessor) {
        return createBytePlane(processor, applyCalibration);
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
        return createColorPlane((ColorProcessor) processor);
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
        return DataTools.shortsToBytes(pixels, littleEndian);
    }

    float[] calibration = processor.getCalibrationTable();
    if (calibration == null) {
        return DataTools.shortsToBytes(pixels, littleEndian);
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

private int getFileIndex(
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

    int fileSizeZ = Boolean.TRUE.equals(options.splitZ)
        ? sizeZ : 1;
    int fileSizeC = Boolean.TRUE.equals(options.splitC)
        ? sizeC : 1;
    int fileSizeT = Boolean.TRUE.equals(options.splitT)
        ? sizeT : 1;

    if (!Boolean.TRUE.equals(options.splitZ)) {
        coordinates[0] = 0;
    }
    if (!Boolean.TRUE.equals(options.splitC)) {
        coordinates[1] = 0;
    }
    if (!Boolean.TRUE.equals(options.splitT)) {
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

    if (writer.getMetadataRetrieve()
        .getPixelsBinDataCount(0) == 0)
    {
        Boolean binDataBigEndian = writer.getMetadataRetrieve()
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
            create16BitColorModel(lookupTable, littleEndian));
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
                ((sourceLut[channel][sourceIndex] *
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

private static final class PixelInfo {
    private final int pixelType;
    private final int samplesPerPixel;

    private PixelInfo(int pixelType, int samplesPerPixel) {
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
    }
}

private static final class MetadataContext {
    private final OMEXMLService service;
    private final IMetadata store;
    private boolean applyCalibration;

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

    private ExportDimensions(int sizeZ, int sizeC, int sizeT) {
        this.sizeZ = sizeZ;
        this.sizeC = sizeC;
        this.sizeT = sizeT;
    }
}