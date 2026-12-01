private static final class ExportOptions {
    private String outfile;
    private Boolean splitZ;
    private Boolean splitC;
    private Boolean splitT;
    private Boolean padded;
    private Boolean saveRoi;
    private String compression;
    private Boolean noLookupTables;
    private boolean windowless;
}

private static final class ExportContext {
    private final IFormatWriter writer;
    private final ExportOptions options;
    private final IMetadata metadata;
    private final OMEXMLService omeService;
    private final int pixelType;
    private final int samplesPerPixel;
    private final LUT[] luts;

    private String[] outputFiles;
    private int sizeZ;
    private int sizeC;
    private int sizeT;
    private int writerPixelType;
    private boolean applyCalibration;

    private ExportContext(
        IFormatWriter writer,
        ExportOptions options,
        IMetadata metadata,
        OMEXMLService omeService,
        int pixelType,
        int samplesPerPixel)
    {
        this.writer = writer;
        this.options = options;
        this.metadata = metadata;
        this.omeService = omeService;
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
        this.luts = new LUT[imp.getNChannels()];
    }
}

private static final class OutputSelection {
    private final String path;
    private final File file;

    private OutputSelection(String path, File file) {
        this.path = path;
        this.file = file;
    }
}

public void run() {
    ExportOptions options = readExportOptions();
    resolveMacroOutput(options);

    if (options.windowless && isEmpty(options.outfile)) {
        options.outfile = createWindowlessOutput();
    }

    OutputSelection output = resolveOutput(options.outfile);
    if (output == null) {
        return;
    }

    options.outfile = output.path;
    applyWindowlessDefaults(options);

    if (!configureSplitOptions(options)) {
        return;
    }

    try (IFormatWriter writer = new ImageWriter().getWriter(options.outfile)) {
        export(writer, output.file, options);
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
    options.outfile = Macro.getValue(arguments, "outfile", null);
    options.splitZ = getBooleanOption(arguments, "splitZ", null);
    options.splitC = getBooleanOption(arguments, "splitC", null);
    options.splitT = getBooleanOption(arguments, "splitT", null);
    options.padded = getBooleanOption(arguments, "padded", null);
    options.saveRoi = getBooleanOption(arguments, "saveRoi", null);
    options.compression = Macro.getValue(arguments, "compression", null);
    options.windowless = Boolean.TRUE.equals(
        getBooleanOption(arguments, "windowless", Boolean.FALSE));
    options.noLookupTables = getBooleanOption(
        arguments, "skip_luts", Boolean.FALSE);

    selectImage(Macro.getValue(arguments, "imageid", null));
    plugin.arg = null;
    return options;
}

private Boolean getBooleanOption(
    String arguments,
    String name,
    Boolean defaultValue)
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
    catch (RuntimeException ignored) {
        // Continue with the current image.
    }
}

private void resolveMacroOutput(ExportOptions options) {
    if (options.outfile != null) {
        return;
    }

    String macroOptions = Macro.getOptions();
    if (macroOptions != null) {
        options.outfile = Macro.getValue(
            macroOptions, "save", null);
    }
}

private String createWindowlessOutput() {
    File temporaryFile = null;
    try {
        String baseName = removeExtension(imp.getTitle());
        String outputName = baseName + ".ome.tif";

        temporaryFile = File.createTempFile(
            baseName, ".ome.tif");
        File directory = temporaryFile.getParentFile();
        deleteFileNamed(directory, outputName);

        String path = new File(
            directory, outputName).getAbsolutePath();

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
    if (directory == null) {
        return;
    }

    File[] files = directory.listFiles();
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

private OutputSelection resolveOutput(String outfile) {
    if (!isEmpty(outfile)) {
        return new OutputSelection(
            outfile, new File(outfile));
    }
    return promptForOutput();
}

private OutputSelection promptForOutput() {
    JFileChooser chooser = createOutputChooser();
    int result = chooser.showSaveDialog(IJ.getInstance());

    if (result != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }

    File selectedFile = appendSelectedExtension(
        chooser, chooser.getSelectedFile());

    if (selectedFile.exists() &&
        !confirmReplacement(chooser, selectedFile))
    {
        Macro.abort();
        return null;
    }

    File parent = selectedFile.getParentFile();
    String directory = parent == null
        ? chooser.getCurrentDirectory().getAbsolutePath()
        : parent.getAbsolutePath();

    OpenDialog.setDefaultDirectory(
        directory + File.separator);

    if (Recorder.record) {
        Recorder.recordPath(
            "save", selectedFile.getAbsolutePath());
    }

    return new OutputSelection(
        selectedFile.getAbsolutePath(), selectedFile);
}

private JFileChooser createOutputChooser() {
    JFileChooser chooser = GUITools.buildFileChooser(
        new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(
            new File(defaultDirectory));
    }

    FileFilter defaultFilter = findDefaultFilter(
        chooser.getChoosableFileFilters());
    if (defaultFilter != null) {
        chooser.setFileFilter(defaultFilter);
    }
    return chooser;
}

private FileFilter findDefaultFilter(FileFilter[] filters) {
    ExtensionFileFilter first = null;

    for (FileFilter filter : filters) {
        if (!(filter instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter extensionFilter =
            (ExtensionFileFilter) filter;

        if (first == null) {
            first = extensionFilter;
        }
        if ("ome.tif".equals(
            extensionFilter.getExtension()))
        {
            return extensionFilter;
        }
    }
    return first;
}

private File appendSelectedExtension(
    JFileChooser chooser,
    File selectedFile)
{
    if (selectedFile.exists()) {
        return selectedFile;
    }

    FileFilter filter = chooser.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return selectedFile;
    }

    String[] extensions =
        ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0 ||
        hasExtension(selectedFile.getName(), extensions))
    {
        return selectedFile;
    }

    return new File(
        selectedFile.getAbsolutePath() + "." + extensions[0]);
}

private boolean hasExtension(
    String name,
    String[] extensions)
{
    String lowerName = name.toLowerCase();
    for (String extension : extensions) {
        if (lowerName.endsWith(
            "." + extension.toLowerCase()))
        {
            return true;
        }
    }
    return false;
}

private boolean confirmReplacement(
    JFileChooser chooser,
    File file)
{
    int result = JOptionPane.showConfirmDialog(
        chooser,
        "The file " + file.getName() +
            " already exists. \nWould you like to replace it?",
        "Replace?",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE);

    return result == JOptionPane.OK_OPTION;
}

private void applyWindowlessDefaults(
    ExportOptions options)
{
    if (!options.windowless) {
        return;
    }

    options.splitZ = defaultBoolean(options.splitZ, false);
    options.splitC = defaultBoolean(options.splitC, false);
    options.splitT = defaultBoolean(options.splitT, false);
    options.padded = defaultBoolean(options.padded, false);
    options.noLookupTables = defaultBoolean(
        options.noLookupTables, false);
}

private Boolean defaultBoolean(
    Boolean value,
    boolean defaultValue)
{
    return value == null
        ? Boolean.valueOf(defaultValue)
        : value;
}

private boolean configureSplitOptions(
    ExportOptions options)
{
    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        options.padded = defaultBoolean(
            options.padded, false);
        options.noLookupTables = defaultBoolean(
            options.noLookupTables, false);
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
    dialog.addCheckbox(
        "Do_not_save_lookup_tables", false);

    Vector<?> checkboxes = dialog.getCheckboxes();
    Checkbox lookupTableCheckbox = (Checkbox)
        checkboxes.get(checkboxes.size() - 1);
    lookupTableCheckbox.setVisible(false);

    dialog.showDialog();
    if (dialog.wasCanceled()) {
        return false;
    }

    options.splitZ = Boolean.valueOf(dialog.getNextBoolean());
    options.splitT = Boolean.valueOf(dialog.getNextBoolean());
    options.splitC = Boolean.valueOf(dialog.getNextBoolean());
    options.padded = Boolean.valueOf(dialog.getNextBoolean());
    options.noLookupTables = Boolean.valueOf(
        dialog.getNextBoolean());
    return true;
}

private void export(
    IFormatWriter writer,
    File selectedFile,
    ExportOptions options)
    throws FormatException, IOException
{
    int[] pixelInfo = getPixelInfo();
    OMEXMLService omeService = createOmeService();
    if (omeService == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    String originalXml = getOriginalXml();
    IMetadata metadata = createMetadata(
        omeService, originalXml);
    if (metadata == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    ExportContext context = new ExportContext(
        writer,
        options,
        metadata,
        omeService,
        pixelInfo[0],
        pixelInfo[1]);

    writer.setWriteSequentially(true);
    configureMetadata(context, originalXml);
    createOutputFiles(context);
    adjustSplitMetadata(context);

    context.writerPixelType = getWriterPixelType();
    if (!writer.isSupportedType(context.writerPixelType)) {
        IJ.error(
            "Pixel type (" +
            FormatTools.getPixelTypeString(
                context.writerPixelType) +
            ") not supported by this format.");
        return;
    }

    if (!configureCompressionAndRois(context)) {
        return;
    }
    if (!prepareOutputFiles(context)) {
        return;
    }

    if (selectedFile != null) {
        selectedFile.delete();
    }
    if (options.compression != null) {
        writer.setCompression(options.compression);
    }
    if (Boolean.TRUE.equals(options.saveRoi)) {
        ROIHandler.saveROIs(metadata);
    }

    writer.setMetadataRetrieve(metadata);
    writePlanes(context);
}

private int[] getPixelInfo() {
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            return new int[] {FormatTools.UINT8, 1};
        case ImagePlus.COLOR_RGB:
            return new int[] {FormatTools.UINT8, 3};
        case ImagePlus.GRAY16:
            return new int[] {FormatTools.UINT16, 1};
        case ImagePlus.GRAY32:
            return new int[] {FormatTools.FLOAT, 1};
        default:
            return new int[] {FormatTools.UINT8, 1};
    }
}

private OMEXMLService createOmeService() {
    try {
        ServiceFactory factory = new ServiceFactory();
        return factory.getInstance(OMEXMLService.class);
    }
    catch (DependencyException ignored) {
        return null;
    }
    catch (ServiceException ignored) {
        return null;
    }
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

private IMetadata createMetadata(
    OMEXMLService service,
    String xml)
{
    try {
        return service.createOMEXMLMetadata(xml);
    }
    catch (ServiceException ignored) {
        return null;
    }
}

private void configureMetadata(
    ExportContext context,
    String originalXml)
{
    initializeMetadataRoot(context.metadata, originalXml);
    removeExistingRois(context.metadata);
    selectExportSeries(
        context.metadata,
        originalXml,
        context.pixelType);

    setImageDimensions(context);
    removeExtraChannels(context);
    ensureMetadataIds(context.metadata);

    context.applyCalibration = configurePixelType(
        context.metadata, context.pixelType);

    configureDimensionOrder(context.metadata);
    configureChannels(context);
    configureCalibration(context.metadata);
    correctStackDimensions(
        context.metadata, context.options.windowless);
    populateOriginalMetadata(context);
    configureFrameRate(context.writer);
    loadChannelLuts(context);
}

private void initializeMetadataRoot(
    IMetadata metadata,
    String originalXml)
{
    if (originalXml == null || metadata.getRoot() == null) {
        metadata.createRoot();
    }
}

private void removeExistingRois(IMetadata metadata) {
    if (!(metadata.getRoot() instanceof OMEXMLMetadataRoot)) {
        return;
    }

    OMEXMLMetadataRoot root =
        (OMEXMLMetadataRoot) metadata.getRoot();

    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    metadata.setRoot(root);
}

private void selectExportSeries(
    IMetadata metadata,
    String originalXml,
    int pixelType)
{
    if (originalXml == null ||
        metadata.getImageCount() <= 1 ||
        !(metadata.getRoot() instanceof OMEXMLMetadataRoot))
    {
        return;
    }

    List<Integer> matches = findMatchingSeries(
        metadata, pixelType);
    int selectedSeries = selectBestSeries(
        metadata, matches);

    OMEXMLMetadataRoot root =
        (OMEXMLMetadataRoot) metadata.getRoot();
    ome.xml.model.Image exportImage =
        root.getImage(selectedSeries);

    List<ome.xml.model.Image> images =
        root.copyImageList();
    for (ome.xml.model.Image image : images) {
        if (!image.equals(exportImage)) {
            root.removeImage(image);
        }
    }
    metadata.setRoot(root);
}

private List<Integer> findMatchingSeries(
    IMetadata metadata,
    int pixelType)
{
    List<Integer> matches = new ArrayList<Integer>();
    String title = imp.getTitle();

    for (int series = 0;
        series < metadata.getImageCount();
        series++)
    {
        PixelType type = metadata.getPixelsType(series);
        String name = metadata.getImageName(series);

        if (type == null || name == null) {
            continue;
        }

        int candidateType = FormatTools.pixelTypeFromString(
            type.toString());
        if (candidateType == pixelType &&
            title.indexOf(name) >= 0)
        {
            matches.add(Integer.valueOf(series));
        }
    }
    return matches;
}

private int selectBestSeries(
    IMetadata metadata,
    List<Integer> matches)
{
    if (matches.size() == 1) {
        return matches.get(0).intValue();
    }
    if (matches.size() < 2) {
        return 0;
    }

    for (Integer candidate : matches) {
        String candidateName = metadata.getImageName(
            candidate.intValue());
        if (!isNameContainedByAnother(
            metadata, matches, candidate, candidateName))
        {
            return candidate.intValue();
        }
    }
    return 0;
}

private boolean isNameContainedByAnother(
    IMetadata metadata,
    List<Integer> matches,
    Integer candidate,
    String candidateName)
{
    if (candidateName == null) {
        return true;
    }

    for (Integer other : matches) {
        if (candidate.equals(other)) {
            continue;
        }

        String otherName = metadata.getImageName(
            other.intValue());
        if (otherName != null &&
            otherName.indexOf(candidateName) >= 0)
        {
            return true;
        }
    }
    return false;
}

private void setImageDimensions(ExportContext context) {
    IMetadata metadata = context.metadata;
    metadata.setPixelsSizeX(
        new PositiveInteger(imp.getWidth()), 0);
    metadata.setPixelsSizeY(
        new PositiveInteger(imp.getHeight()), 0);
    metadata.setPixelsSizeZ(
        new PositiveInteger(imp.getNSlices()), 0);
    metadata.setPixelsSizeC(
        new PositiveInteger(
            context.samplesPerPixel * imp.getNChannels()),
        0);
    metadata.setPixelsSizeT(
        new PositiveInteger(imp.getNFrames()), 0);
}

private void removeExtraChannels(ExportContext context) {
    try {
        context.omeService.removeChannels(
            context.omeService.getOMEMetadata(
                context.metadata),
            0,
            imp.getNChannels());
    }
    catch (ServiceException ignored) {
        // Retain existing channel metadata.
    }
}

private void ensureMetadataIds(IMetadata metadata) {
    if (metadata.getImageID(0) == null) {
        metadata.setImageID(
            MetadataTools.createLSID("Image", 0), 0);
    }
    if (metadata.getPixelsID(0) == null) {
        metadata.setPixelsID(
            MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private boolean configurePixelType(
    IMetadata metadata,
    int pixelType)
{
    try {
        PixelType storedPixelType =
            metadata.getPixelsType(0);
        int originalType = storedPixelType == null
            ? -1
            : FormatTools.pixelTypeFromString(
                storedPixelType.toString());

        if (pixelType == originalType) {
            return false;
        }

        boolean signedCompatible =
            storedPixelType != null &&
            FormatTools.isSigned(originalType) &&
            FormatTools.getBytesPerPixel(originalType) ==
                FormatTools.getBytesPerPixel(pixelType);

        if (signedCompatible) {
            return true;
        }

        metadata.setPixelsType(
            PixelType.fromString(
                FormatTools.getPixelTypeString(pixelType)),
            0);
    }
    catch (EnumerationException ignored) {
        // Retain the current type if it cannot be converted.
    }
    return false;
}

private void configureDimensionOrder(IMetadata metadata) {
    if (metadata.getPixelsBinDataCount(0) == 0 ||
        metadata.getPixelsBinDataBigEndian(0, 0) == null)
    {
        metadata.setPixelsBinDataBigEndian(
            Boolean.FALSE, 0, 0);
    }

    if (metadata.getPixelsDimensionOrder(0) != null) {
        return;
    }

    try {
        metadata.setPixelsDimensionOrder(
            DimensionOrder.fromString(ORDER), 0);
    }
    catch (EnumerationException ignored) {
        // Retain the current dimension order.
    }
}

private void configureChannels(ExportContext context) {
    IMetadata metadata = context.metadata;

    for (int channel = 0;
        channel < imp.getNChannels();
        channel++)
    {
        if (channel >= metadata.getChannelCount(0) ||
            metadata.getChannelID(0, channel) == null)
        {
            metadata.setChannelID(
                MetadataTools.createLSID(
                    "Channel", 0, channel),
                0,
                channel);
        }

        metadata.setChannelSamplesPerPixel(
            new PositiveInteger(context.samplesPerPixel),
            0,
            channel);
    }
}

private void loadChannelLuts(ExportContext context) {
    if (!(imp instanceof CompositeImage)) {
        return;
    }

    CompositeImage composite = (CompositeImage) imp;
    for (int channel = 0;
        channel < context.luts.length;
        channel++)
    {
        context.luts[channel] =
            composite.getChannelLut(channel + 1);
    }
}

private void configureCalibration(IMetadata metadata) {
    Calibration calibration = imp.getCalibration();

    metadata.setPixelsPhysicalSizeX(
        FormatTools.getPhysicalSizeX(
            calibration.pixelWidth,
            calibration.getXUnit()),
        0);
    metadata.setPixelsPhysicalSizeY(
        FormatTools.getPhysicalSizeY(
            calibration.pixelHeight,
            calibration.getYUnit()),
        0);
    metadata.setPixelsPhysicalSizeZ(
        FormatTools.getPhysicalSizeZ(
            calibration.pixelDepth,
            calibration.getZUnit()),
        0);
    metadata.setPixelsTimeIncrement(
        FormatTools.getTime(
            Double.valueOf(calibration.frameInterval),
            calibration.getTimeUnit()),
        0);
}

private void correctStackDimensions(
    IMetadata metadata,
    boolean windowless)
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
            " planes will be exported. If you wish to export all of the " +
            "planes,\nselect 'Cancel' and convert the Image5D window " +
            "to a stack.");
    }

    metadata.setPixelsSizeZ(
        new PositiveInteger(actualPlanes), 0);
    metadata.setPixelsSizeC(
        new PositiveInteger(1), 0);
    metadata.setPixelsSizeT(
        new PositiveInteger(1), 0);
}

private void populateOriginalMetadata(
    ExportContext context)
{
    Hashtable<String, Object> originalMetadata =
        new Hashtable<String, Object>();
    Object info = imp.getProperty("Info");

    if (info != null) {
        parseOriginalMetadata(
            context.writer,
            info.toString(),
            originalMetadata);
    }

    try {
        context.omeService.populateOriginalMetadata(
            context.omeService.getOMEMetadata(
                context.metadata),
            originalMetadata);
    }
    catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private void parseOriginalMetadata(
    IFormatWriter writer,
    String imageInfo,
    Hashtable<String, Object> metadata)
{
    String[] lines = imageInfo.split("\n");
    for (String line : lines) {
        int separator = line.lastIndexOf('=');
        if (separator <= 0) {
            continue;
        }

        String key = line.substring(
            0, separator).trim();
        String value = line.substring(
            separator + 1).trim();

        metadata.put(key, value);
        if (key.endsWith("BitsPerPixel")) {
            setValidBitsPerPixel(writer, value);
        }
    }
}

private void setValidBitsPerPixel(
    IFormatWriter writer,
    String value)
{
    try {
        writer.setValidBitsPerPixel(
            Integer.parseInt(value));
    }
    catch (NumberFormatException ignored) {
        // Ignore malformed original metadata.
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
        rate = (int) (
            1.0 / calibration.frameInterval);
    }
    else {
        rate = (int) Prefs.getDouble(
            Prefs.FPS, 7.0);
    }

    if (rate > 0) {
        writer.setFramesPerSecond(rate);
    }
}

private void createOutputFiles(ExportContext context) {
    context.sizeZ = context.metadata
        .getPixelsSizeZ(0).getValue();
    context.sizeC = context.metadata
        .getPixelsSizeC(0).getValue();
    context.sizeT = context.metadata
        .getPixelsSizeT(0).getValue();

    if (!isSplitExport(context.options)) {
        context.outputFiles =
            new String[] {context.options.outfile};
        return;
    }

    int count =
        splitSize(context.options.splitZ, context.sizeZ) *
        splitSize(context.options.splitC, context.sizeC) *
        splitSize(context.options.splitT, context.sizeT);

    context.outputFiles = new String[count];
    String pattern = createOutputPattern(context.options);
    int next = 0;

    int outputT = splitSize(
        context.options.splitT, context.sizeT);
    int outputZ = splitSize(
        context.options.splitZ, context.sizeZ);
    int outputC = splitSize(
        context.options.splitC, context.sizeC);

    for (int t = 0; t < outputT; t++) {
        for (int z = 0; z < outputZ; z++) {
            for (int c = 0; c < outputC; c++) {
                int index = FormatTools.getIndex(
                    ORDER,
                    context.sizeZ,
                    context.sizeC,
                    context.sizeT,
                    context.sizeZ *
                        context.sizeC *
                        context.sizeT,
                    z,
                    c,
                    t);

                context.outputFiles[next++] =
                    FormatTools.getFilename(
                        0,
                        index,
                        context.metadata,
                        pattern,
                        Boolean.TRUE.equals(
                            context.options.padded));
            }
        }
    }
}

private boolean isSplitExport(ExportOptions options) {
    return Boolean.TRUE.equals(options.splitZ) ||
        Boolean.TRUE.equals(options.splitC) ||
        Boolean.TRUE.equals(options.splitT);
}

private int splitSize(Boolean split, int size) {
    return Boolean.TRUE.equals(split) ? size : 1;
}

private String createOutputPattern(
    ExportOptions options)
{
    String[] pathParts = splitPathAtExtension(
        options.outfile);
    StringBuilder pattern = new StringBuilder(
        pathParts[0]);

    if (Boolean.TRUE.equals(options.splitZ)) {
        pattern.append("_Z%z");
    }
    if (Boolean.TRUE.equals(options.splitC)) {
        pattern.append("_C%c");
    }
    if (Boolean.TRUE.equals(options.splitT)) {
        pattern.append("_T%t");
    }

    pattern.append(pathParts[1]);
    return pattern.toString();
}

private String[] splitPathAtExtension(String path) {
    int separator = Math.max(
        path.lastIndexOf('/'),
        path.lastIndexOf('\\'));
    int dot = path.indexOf('.', separator + 1);

    if (dot < 0) {
        return new String[] {path, ""};
    }

    return new String[] {
        path.substring(0, dot),
        path.substring(dot)
    };
}

private void adjustSplitMetadata(
    ExportContext context)
{
    if (context.writer.getFormat().startsWith("OME")) {
        return;
    }

    if (Boolean.TRUE.equals(context.options.splitZ)) {
        context.metadata.setPixelsSizeZ(
            new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(context.options.splitC)) {
        context.metadata.setPixelsSizeC(
            new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(context.options.splitT)) {
        context.metadata.setPixelsSizeT(
            new PositiveInteger(1), 0);
    }
}

private int getWriterPixelType() {
    ImageProcessor processor =
        imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    BufferedImage buffered = AWTImageTools.makeBuffered(
        image, processor.getColorModel());

    if (processor instanceof ColorProcessor) {
        return FormatTools.UINT8;
    }
    if (processor instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }
    return AWTImageTools.getPixelType(buffered);
}

private boolean configureCompressionAndRois(
    ExportContext context)
{
    String[] codecs =
        context.writer.getCompressionTypes();

    if (codecs == null || codecs.length <= 1) {
        return true;
    }
    if (contains(
        codecs, context.options.compression))
    {
        return true;
    }
    if (context.options.windowless) {
        return true;
    }

    GenericDialog dialog = new GenericDialog(
        "Bio-Formats Exporter Options");
    dialog.addChoice(
        "Compression type: ", codecs, codecs[0]);
    dialog.addCheckbox(
        "Export ROIs",
        context.options.saveRoi == null ||
            context.options.saveRoi.booleanValue());
    dialog.showDialog();

    if (dialog.wasCanceled()) {
        return false;
    }

    context.options.saveRoi = Boolean.valueOf(
        dialog.getNextBoolean());
    context.options.compression =
        dialog.getNextChoice();
    return true;
}

private boolean contains(
    String[] values,
    String expected)
{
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
    ExportContext context)
{
    if (context.outputFiles.length <= 1 ||
        !anyOutputFileExists(context.outputFiles))
    {
        return true;
    }

    if (context.options.windowless) {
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

    if (result != JOptionPane.OK_OPTION) {
        return false;
    }

    for (String outputFile : context.outputFiles) {
        new File(outputFile).delete();
    }
    return true;
}

private boolean anyOutputFileExists(
    String[] outputFiles)
{
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            IJ.error(outputFile + " already exists");
            return true;
        }
    }
    return false;
}

private void writePlanes(ExportContext context)
    throws FormatException, IOException
{
    ImageStack stack = imp.getImageStack();
    int stackSize = imp.getImageStackSize();
    boolean writeStack =
        context.writer.canDoStacks() && stackSize > 1;
    int start = writeStack
        ? 0
        : imp.getCurrentSlice() - 1;
    int end = writeStack
        ? stackSize
        : start + 1;

    boolean littleEndian = isLittleEndian(
        context.writer);
    int[] planeNumbers =
        new int[context.outputFiles.length];

    context.writer.setInterleaved(false);

    for (int planeIndex = start;
        planeIndex < end;
        planeIndex++)
    {
        updateProgress(
            writeStack, planeIndex, stackSize);

        ImageProcessor processor = unwrapProcessor(
            stack.getProcessor(planeIndex + 1));
        byte[] plane = createPlane(
            processor,
            littleEndian,
            context.applyCalibration);

        if (processor instanceof ColorProcessor &&
            planeIndex == start)
        {
            context.sizeC /= 3;
        }

        int fileIndex = getOutputFileIndex(
            context,
            planeIndex,
            stackSize,
            writeStack);

        context.writer.changeOutputFile(
            context.outputFiles[fileIndex]);
        applyLookupTable(
            context,
            processor,
            planeIndex,
            stackSize,
            littleEndian);

        context.writer.saveBytes(
            planeNumbers[fileIndex]++, plane);
    }
}

private boolean isLittleEndian(IFormatWriter writer) {
    Boolean bigEndian = writer.getMetadataRetrieve()
        .getPixelsBigEndian(0);
    if (bigEndian != null) {
        return !bigEndian.booleanValue();
    }

    if (writer.getMetadataRetrieve()
        .getPixelsBinDataCount(0) != 0)
    {
        return false;
    }

    bigEndian = writer.getMetadataRetrieve()
        .getPixelsBinDataBigEndian(0, 0);
    return bigEndian != null &&
        !bigEndian.booleanValue();
}

private void updateProgress(
    boolean writeStack,
    int plane,
    int stackSize)
{
    if (writeStack) {
        BF.status(
            false,
            "Saving plane " +
                (plane + 1) + "/" + stackSize);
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
        return ((RecordedImageProcessor) processor)
            .getChild();
    }
    return processor;
}

private byte[] createPlane(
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
            processor,
            littleEndian,
            applyCalibration);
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
    ImageProcessor processor,
    boolean applyCalibration)
{
    byte[] pixels = (byte[]) processor.getPixels();
    if (!applyCalibration) {
        return pixels;
    }

    float[] calibration =
        processor.getCalibrationTable();
    if (calibration == null) {
        return pixels;
    }

    byte[] plane = new byte[pixels.length];
    for (int index = 0;
        index < pixels.length;
        index++)
    {
        plane[index] = (byte)
            calibration[pixels[index] & 0xff];
    }
    return plane;
}

private byte[] createShortPlane(
    ImageProcessor processor,
    boolean littleEndian,
    boolean applyCalibration)
{
    short[] pixels =
        (short[]) processor.getPixels();

    if (!applyCalibration) {
        return DataTools.shortsToBytes(
            pixels, littleEndian);
    }

    float[] calibration =
        processor.getCalibrationTable();
    if (calibration == null) {
        return DataTools.shortsToBytes(
            pixels, littleEndian);
    }

    byte[] plane = new byte[pixels.length * 2];
    for (int index = 0;
        index < pixels.length;
        index++)
    {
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

private byte[] createColorPlane(
    ColorProcessor processor)
{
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
        channels[2],
        0,
        plane,
        2 * planeSize,
        planeSize);
    return plane;
}

private int getOutputFileIndex(
    ExportContext context,
    int plane,
    int stackSize,
    boolean writeStack)
{
    if (!writeStack) {
        return 0;
    }

    int[] coordinates = FormatTools.getZCTCoords(
        ORDER,
        context.sizeZ,
        context.sizeC,
        context.sizeT,
        stackSize,
        plane);

    int fileZ = Boolean.TRUE.equals(
        context.options.splitZ) ? context.sizeZ : 1;
    int fileC = Boolean.TRUE.equals(
        context.options.splitC) ? context.sizeC : 1;
    int fileT = Boolean.TRUE.equals(
        context.options.splitT) ? context.sizeT : 1;

    if (!Boolean.TRUE.equals(context.options.splitZ)) {
        coordinates[0] = 0;
    }
    if (!Boolean.TRUE.equals(context.options.splitC)) {
        coordinates[1] = 0;
    }
    if (!Boolean.TRUE.equals(context.options.splitT)) {
        coordinates[2] = 0;
    }

    return FormatTools.getIndex(
        ORDER,
        fileZ,
        fileC,
        fileT,
        fileZ * fileC * fileT,
        coordinates[0],
        coordinates[1],
        coordinates[2]);
}

private void applyLookupTable(
    ExportContext context,
    ImageProcessor processor,
    int plane,
    int stackSize,
    boolean littleEndian)
{
    if (processor.isDefaultLut() ||
        Boolean.TRUE.equals(
            context.options.noLookupTables))
    {
        return;
    }

    int channel = FormatTools.getZCTCoords(
        ORDER,
        context.sizeZ,
        context.sizeC,
        context.sizeT,
        stackSize,
        plane)[1];

    if (channel < 0 ||
        channel >= context.luts.length ||
        context.luts[channel] == null)
    {
        context.writer.setColorModel(
            processor.getColorModel());
        return;
    }

    int bytesPerPixel = FormatTools.getBytesPerPixel(
        context.writerPixelType);

    if (bytesPerPixel == 1) {
        context.writer.setColorModel(
            context.luts[channel]);
    }
    else if (bytesPerPixel == 2) {
        context.writer.setColorModel(
            create16BitColorModel(
                context.luts[channel],
                littleEndian));
    }
}

private Index16ColorModel create16BitColorModel(
    LUT source,
    boolean littleEndian)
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
            int sourceIndex = Math.min(
                index / bins, sourceSize - 1);
            expanded[channel][index] = (short) (
                (sourceLut[channel][sourceIndex] *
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