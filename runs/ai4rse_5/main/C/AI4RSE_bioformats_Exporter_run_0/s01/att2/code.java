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

private static final class OutputSelection {
    private final String path;
    private final File file;

    private OutputSelection(String path, File file) {
        this.path = path;
        this.file = file;
    }
}

private static final class PixelInfo {
    private final int pixelType;
    private final int samplesPerPixel;

    private PixelInfo(int pixelType, int samplesPerPixel) {
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
    }
}

private static final class OutputPlan {
    private final String[] files;
    private final int sizeZ;
    private int sizeC;
    private final int sizeT;

    private OutputPlan(String[] files, int sizeZ, int sizeC, int sizeT) {
        this.files = files;
        this.sizeZ = sizeZ;
        this.sizeC = sizeC;
        this.sizeT = sizeT;
    }
}

private static final class FileWithName {
    private final File file;
    private final String name;

    private FileWithName(File file, String name) {
        this.file = file;
        this.name = name;
    }
}

public void run() {
    ExportOptions options = readOptions();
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
    if (!configureMultiFileOptions(options)) {
        return;
    }

    try (IFormatWriter writer =
        new ImageWriter().getWriter(options.outfile))
    {
        export(writer, output.file, options);
    }
    catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}

private ExportOptions readOptions() {
    ExportOptions options = new ExportOptions();
    if (plugin.arg == null) {
        return options;
    }

    String arguments = plugin.arg;
    options.outfile = Macro.getValue(arguments, "outfile", null);
    options.splitZ = readBooleanArgument(arguments, "splitZ", null);
    options.splitC = readBooleanArgument(arguments, "splitC", null);
    options.splitT = readBooleanArgument(arguments, "splitT", null);
    options.padded = readBooleanArgument(arguments, "padded", null);
    options.saveRoi = readBooleanArgument(arguments, "saveRoi", null);
    options.compression =
        Macro.getValue(arguments, "compression", null);
    options.windowless = Boolean.TRUE.equals(
        readBooleanArgument(arguments, "windowless", Boolean.FALSE));
    options.noLookupTables = readBooleanArgument(
        arguments, "skip_luts", Boolean.FALSE);

    selectImage(Macro.getValue(arguments, "imageid", null));
    plugin.arg = null;
    return options;
}

private Boolean readBooleanArgument(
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
        options.outfile =
            Macro.getValue(macroOptions, "save", null);
    }
}

private String createWindowlessOutput() {
    File temporaryFile = null;
    try {
        String baseName = removeExtension(imp.getTitle());
        String outputName = baseName + ".ome.tif";
        temporaryFile =
            File.createTempFile(baseName, ".ome.tif");

        File directory = temporaryFile.getParentFile();
        deleteNamedFile(directory, outputName);

        String path =
            new File(directory, outputName).getAbsolutePath();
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
        return new OutputSelection(outfile, new File(outfile));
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

    File selectedFile = chooser.getSelectedFile();
    String name = chooser.getName(selectedFile);

    if (!selectedFile.exists()) {
        FileWithName adjusted =
            applySelectedExtension(chooser, selectedFile, name);
        selectedFile = adjusted.file;
        name = adjusted.name;
    }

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
        Recorder.recordPath("save", selectedFile.getAbsolutePath());
    }

    return new OutputSelection(
        selectedFile.getAbsolutePath(), selectedFile);
}

private JFileChooser createOutputChooser() {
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

private FileFilter findDefaultOutputFilter(
    FileFilter[] filters)
{
    ExtensionFileFilter firstExtensionFilter = null;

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

private FileWithName applySelectedExtension(
    JFileChooser chooser, File selectedFile, String name)
{
    FileFilter filter = chooser.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return new FileWithName(selectedFile, name);
    }

    String[] extensions =
        ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0 ||
        hasExtension(name, extensions))
    {
        return new FileWithName(selectedFile, name);
    }

    String extension = extensions[0];
    String adjustedName = name + "." + extension;
    File parent = selectedFile.getParentFile();
    File adjustedFile = parent == null
        ? new File(adjustedName)
        : new File(parent, adjustedName);

    return new FileWithName(adjustedFile, adjustedName);
}

private boolean hasExtension(
    String name, String[] extensions)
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
    JFileChooser chooser, File file)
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
    options.noLookupTables =
        defaultBoolean(options.noLookupTables, false);
}

private Boolean defaultBoolean(
    Boolean value, boolean defaultValue)
{
    return value == null
        ? Boolean.valueOf(defaultValue)
        : value;
}

private boolean configureMultiFileOptions(
    ExportOptions options)
{
    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        options.padded =
            defaultBoolean(options.padded, false);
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

    options.splitZ = dialog.getNextBoolean();
    options.splitT = dialog.getNextBoolean();
    options.splitC = dialog.getNextBoolean();
    options.padded = dialog.getNextBoolean();
    options.noLookupTables = dialog.getNextBoolean();
    return true;
}

private void export(
    IFormatWriter writer,
    File selectedFile,
    ExportOptions options)
    throws FormatException, IOException
{
    PixelInfo pixelInfo = getPixelInfo();
    writer.setWriteSequentially(true);

    OMEXMLService service = createOMEXMLService();
    if (service == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    String xml = getOriginalXml();
    IMetadata metadata = createMetadata(service, xml);
    if (metadata == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    boolean applyCalibration = configureMetadata(
        writer, service, metadata, xml, pixelInfo,
        options.windowless);

    OutputPlan outputPlan =
        createOutputPlan(metadata, options);
    adjustMetadataForSplitFiles(
        writer, metadata, options);

    int writerPixelType = getWriterPixelType();
    if (!writer.isSupportedType(writerPixelType)) {
        IJ.error(
            "Pixel type (" +
            FormatTools.getPixelTypeString(writerPixelType) +
            ") not supported by this format.");
        return;
    }

    if (!configureCompressionAndRois(writer, options)) {
        return;
    }
    if (!prepareOutputFiles(
        outputPlan.files, options.windowless))
    {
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
    writePlanes(
        writer,
        outputPlan,
        options,
        writerPixelType,
        applyCalibration);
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

private OMEXMLService createOMEXMLService() {
    try {
        ServiceFactory factory = new ServiceFactory();
        return factory.getInstance(OMEXMLService.class);
    }
    catch (DependencyException | ServiceException ignored) {
        return null;
    }
}

private String getOriginalXml() {
    FileInfo fileInfo = imp.getOriginalFileInfo();
    if (fileInfo == null ||
        fileInfo.description == null ||
        !fileInfo.description.contains("xml"))
    {
        return null;
    }
    return fileInfo.description;
}

private IMetadata createMetadata(
    OMEXMLService service, String xml)
{
    try {
        return service.createOMEXMLMetadata(xml);
    }
    catch (ServiceException ignored) {
        return null;
    }
}

private boolean configureMetadata(
    IFormatWriter writer,
    OMEXMLService service,
    IMetadata metadata,
    String xml,
    PixelInfo pixelInfo,
    boolean windowless)
{
    removeExistingRois(metadata);
    selectExportedSeries(
        metadata, xml, pixelInfo.pixelType);

    metadata.setPixelsSizeX(
        new PositiveInteger(imp.getWidth()), 0);
    metadata.setPixelsSizeY(
        new PositiveInteger(imp.getHeight()), 0);
    metadata.setPixelsSizeZ(
        new PositiveInteger(imp.getNSlices()), 0);
    metadata.setPixelsSizeC(
        new PositiveInteger(
            pixelInfo.samplesPerPixel *
            imp.getNChannels()),
        0);
    metadata.setPixelsSizeT(
        new PositiveInteger(imp.getNFrames()), 0);

    removeExtraChannels(service, metadata);
    ensureMetadataIds(metadata);

    boolean applyCalibration = configurePixelType(
        metadata, pixelInfo.pixelType);
    configureDimensionMetadata(metadata);
    configureChannels(
        metadata, pixelInfo.samplesPerPixel);
    configureCalibration(metadata);
    correctStackDimensions(metadata, windowless);
    populateOriginalMetadata(
        writer, service, metadata);
    configureFrameRate(writer);

    return applyCalibration;
}

private void removeExistingRois(IMetadata metadata) {
    OMEXMLMetadataRoot root =
        (OMEXMLMetadataRoot) metadata.getRoot();

    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    metadata.setRoot(root);
}

private void selectExportedSeries(
    IMetadata metadata, String xml, int pixelType)
{
    if (xml == null) {
        metadata.createRoot();
        return;
    }
    if (metadata.getImageCount() <= 1) {
        return;
    }

    List<Integer> matches =
        findMatchingSeries(metadata, pixelType);
    int series = selectBestSeries(metadata, matches);

    OMEXMLMetadataRoot root =
        (OMEXMLMetadataRoot) metadata.getRoot();
    ome.xml.model.Image exportImage =
        root.getImage(series);

    for (ome.xml.model.Image image :
        root.copyImageList())
    {
        if (!image.equals(exportImage)) {
            root.removeImage(image);
        }
    }
    metadata.setRoot(root);
}

private List<Integer> findMatchingSeries(
    IMetadata metadata, int pixelType)
{
    List<Integer> matches =
        new ArrayList<Integer>();
    String title = imp.getTitle();

    for (int series = 0;
        series < metadata.getImageCount();
        series++)
    {
        PixelType type = metadata.getPixelsType(series);
        String imageName = metadata.getImageName(series);
        if (type == null || imageName == null) {
            continue;
        }

        int candidateType =
            FormatTools.pixelTypeFromString(
                type.toString());
        if (candidateType == pixelType &&
            title.contains(imageName))
        {
            matches.add(series);
        }
    }

    return matches;
}

private int selectBestSeries(
    IMetadata metadata, List<Integer> matches)
{
    if (matches.size() == 1) {
        return matches.get(0).intValue();
    }
    if (matches.size() < 2) {
        return 0;
    }

    for (Integer candidate : matches) {
        String candidateName =
            metadata.getImageName(candidate.intValue());
        if (!isContainedByAnotherSeries(
            metadata, matches, candidate, candidateName))
        {
            return candidate.intValue();
        }
    }

    return 0;
}

private boolean isContainedByAnotherSeries(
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

        String otherName =
            metadata.getImageName(other.intValue());
        if (otherName != null &&
            otherName.contains(candidateName))
        {
            return true;
        }
    }

    return false;
}

private void removeExtraChannels(
    OMEXMLService service, IMetadata metadata)
{
    try {
        service.removeChannels(
            service.getOMEMetadata(metadata),
            0,
            imp.getNChannels());
    }
    catch (ServiceException ignored) {
        // Retain the existing channel metadata.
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
    IMetadata metadata, int pixelType)
{
    try {
        PixelType storedType = metadata.getPixelsType(0);
        int originalType = storedType == null
            ? -1
            : FormatTools.pixelTypeFromString(
                storedType.toString());

        if (pixelType == originalType) {
            return FormatTools.isSigned(originalType);
        }

        boolean compatibleSignedType =
            storedType != null &&
            FormatTools.isSigned(originalType) &&
            FormatTools.getBytesPerPixel(originalType) ==
                FormatTools.getBytesPerPixel(pixelType);

        if (compatibleSignedType) {
            return true;
        }

        metadata.setPixelsType(
            PixelType.fromString(
                FormatTools.getPixelTypeString(pixelType)),
            0);
        return false;
    }
    catch (EnumerationException ignored) {
        return false;
    }
}

private void configureDimensionMetadata(
    IMetadata metadata)
{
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

private void configureChannels(
    IMetadata metadata, int samplesPerPixel)
{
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
            new PositiveInteger(samplesPerPixel),
            0,
            channel);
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
    IMetadata metadata, boolean windowless)
{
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
    IFormatWriter writer,
    OMEXMLService service,
    IMetadata metadata)
{
    Hashtable<String, Object> originalMetadata =
        new Hashtable<String, Object>();
    Object info = imp.getProperty("Info");

    if (info != null) {
        parseOriginalMetadata(
            writer,
            info.toString(),
            originalMetadata);
    }

    try {
        service.populateOriginalMetadata(
            service.getOMEMetadata(metadata),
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
    for (String line : imageInfo.split("\n")) {
        int separator = line.lastIndexOf('=');
        if (separator <= 0) {
            continue;
        }

        String key =
            line.substring(0, separator).trim();
        String value =
            line.substring(separator + 1).trim();
        metadata.put(key, value);

        if (key.endsWith("BitsPerPixel")) {
            try {
                writer.setValidBitsPerPixel(
                    Integer.parseInt(value));
            }
            catch (NumberFormatException ignored) {
                // Ignore invalid original metadata values.
            }
        }
    }
}

private void configureFrameRate(
    IFormatWriter writer)
{
    Calibration calibration = imp.getCalibration();
    int rate;

    if (calibration.fps != 0.0) {
        rate = (int) calibration.fps;
    }
    else if (calibration.frameInterval != 0.0 &&
        "sec".equals(calibration.getTimeUnit()))
    {
        rate =
            (int) (1.0 / calibration.frameInterval);
    }
    else {
        rate = (int) Prefs.getDouble(
            Prefs.FPS, 7.0);
    }

    if (rate > 0) {
        writer.setFramesPerSecond(rate);
    }
}

private OutputPlan createOutputPlan(
    IMetadata metadata, ExportOptions options)
{
    int sizeZ =
        metadata.getPixelsSizeZ(0).getValue();
    int sizeC =
        metadata.getPixelsSizeC(0).getValue();
    int sizeT =
        metadata.getPixelsSizeT(0).getValue();

    if (!isSplitExport(options)) {
        return new OutputPlan(
            new String[] {options.outfile},
            sizeZ,
            sizeC,
            sizeT);
    }

    int fileCount =
        splitDimensionSize(options.splitZ, sizeZ) *
        splitDimensionSize(options.splitC, sizeC) *
        splitDimensionSize(options.splitT, sizeT);

    String[] files = new String[fileCount];
    String[] pathParts =
        splitPathAtExtension(options.outfile);
    String pattern = createOutputPattern(
        pathParts, options);
    int nextFile = 0;

    int outputT =
        splitDimensionSize(options.splitT, sizeT);
    int outputZ =
        splitDimensionSize(options.splitZ, sizeZ);
    int outputC =
        splitDimensionSize(options.splitC, sizeC);

    for (int t = 0; t < outputT; t++) {
        for (int z = 0; z < outputZ; z++) {
            for (int c = 0; c < outputC; c++) {
                int index = FormatTools.getIndex(
                    ORDER,
                    sizeZ,
                    sizeC,
                    sizeT,
                    sizeZ * sizeC * sizeT,
                    z,
                    c,
                    t);
                files[nextFile++] =
                    FormatTools.getFilename(
                        0,
                        index,
                        metadata,
                        pattern,
                        Boolean.TRUE.equals(
                            options.padded));
            }
        }
    }

    return new OutputPlan(
        files, sizeZ, sizeC, sizeT);
}

private boolean isSplitExport(
    ExportOptions options)
{
    return Boolean.TRUE.equals(options.splitZ) ||
        Boolean.TRUE.equals(options.splitC) ||
        Boolean.TRUE.equals(options.splitT);
}

private int splitDimensionSize(
    Boolean split, int size)
{
    return Boolean.TRUE.equals(split) ? size : 1;
}

private String createOutputPattern(
    String[] pathParts, ExportOptions options)
{
    StringBuilder pattern =
        new StringBuilder(pathParts[0]);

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
    int extension = path.indexOf('.', separator + 1);

    if (extension < 0) {
        return new String[] {path, ""};
    }

    return new String[] {
        path.substring(0, extension),
        path.substring(extension)
    };
}

private void adjustMetadataForSplitFiles(
    IFormatWriter writer,
    IMetadata metadata,
    ExportOptions options)
{
    if (writer.getFormat().startsWith("OME")) {
        return;
    }

    if (Boolean.TRUE.equals(options.splitZ)) {
        metadata.setPixelsSizeZ(
            new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitC)) {
        metadata.setPixelsSizeC(
            new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitT)) {
        metadata.setPixelsSizeT(
            new PositiveInteger(1), 0);
    }
}

private int getWriterPixelType() {
    ImageProcessor processor =
        imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    BufferedImage buffered =
        AWTImageTools.makeBuffered(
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
    IFormatWriter writer,
    ExportOptions options)
{
    String[] codecs = writer.getCompressionTypes();
    if (codecs == null || codecs.length <= 1) {
        return true;
    }

    if (contains(codecs, options.compression) ||
        options.windowless)
    {
        return true;
    }

    GenericDialog dialog = new GenericDialog(
        "Bio-Formats Exporter Options");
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

private boolean contains(
    String[] values, String expected)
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
    String[] outputFiles, boolean windowless)
{
    if (outputFiles.length <= 1 ||
        !anyFileExists(outputFiles))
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

    if (result != JOptionPane.OK_OPTION) {
        return false;
    }

    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
    return true;
}

private boolean anyFileExists(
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

private void writePlanes(
    IFormatWriter writer,
    OutputPlan outputPlan,
    ExportOptions options,
    int writerPixelType,
    boolean applyCalibration)
    throws FormatException, IOException
{
    ImageStack stack = imp.getImageStack();
    int stackSize = imp.getImageStackSize();
    boolean writeStack =
        writer.canDoStacks() && stackSize > 1;
    int start =
        writeStack ? 0 : imp.getCurrentSlice() - 1;
    int end =
        writeStack ? stackSize : start + 1;
    boolean littleEndian = isLittleEndian(writer);
    LUT[] luts = getChannelLuts();

    writer.setInterleaved(false);
    int[] planeNumbers =
        new int[outputPlan.files.length];

    for (int index = start; index < end; index++) {
        updateProgress(writeStack, index, stackSize);

        ImageProcessor processor = unwrapProcessor(
            stack.getProcessor(index + 1));
        byte[] plane = createPlane(
            processor,
            littleEndian,
            applyCalibration);

        if (processor instanceof ColorProcessor &&
            index == start)
        {
            outputPlan.sizeC /= 3;
        }

        int fileIndex = getOutputFileIndex(
            index,
            stackSize,
            writeStack,
            outputPlan,
            options);

        writer.changeOutputFile(
            outputPlan.files[fileIndex]);
        applyLookupTable(
            writer,
            processor,
            luts,
            index,
            stackSize,
            outputPlan,
            options,
            writerPixelType,
            littleEndian);

        writer.saveBytes(
            planeNumbers[fileIndex]++, plane);
    }
}

private boolean isLittleEndian(
    IFormatWriter writer)
{
    if (writer.getMetadataRetrieve()
        .getPixelsBigEndian(0) != null)
    {
        return !writer.getMetadataRetrieve()
            .getPixelsBigEndian(0)
            .booleanValue();
    }

    if (writer.getMetadataRetrieve()
        .getPixelsBinDataCount(0) == 0)
    {
        Boolean bigEndian = writer.getMetadataRetrieve()
            .getPixelsBinDataBigEndian(0, 0);
        return bigEndian != null &&
            !bigEndian.booleanValue();
    }

    return false;
}

private LUT[] getChannelLuts() {
    LUT[] luts = new LUT[imp.getNChannels()];
    if (!(imp instanceof CompositeImage)) {
        return luts;
    }

    CompositeImage composite =
        (CompositeImage) imp;
    for (int channel = 0;
        channel < luts.length;
        channel++)
    {
        luts[channel] =
            composite.getChannelLut(channel + 1);
    }
    return luts;
}

private void updateProgress(
    boolean writeStack, int index, int stackSize)
{
    if (writeStack) {
        BF.status(
            false,
            "Saving plane " +
            (index + 1) + "/" + stackSize);
        BF.progress(false, index, stackSize);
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
    byte[] pixels =
        (byte[]) processor.getPixels();
    if (!applyCalibration) {
        return pixels;
    }

    float[] calibration =
        processor.getCalibrationTable();
    if (calibration == null) {
        return pixels;
    }

    byte[] plane = new byte[pixels.length];
    for (int pixel = 0;
        pixel < pixels.length;
        pixel++)
    {
        plane[pixel] = (byte)
            calibration[pixels[pixel] & 0xff];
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

    byte[] plane =
        new byte[pixels.length * 2];
    for (int pixel = 0;
        pixel < pixels.length;
        pixel++)
    {
        short value = (short)
            calibration[pixels[pixel] & 0xffff];
        DataTools.unpackBytes(
            value,
            plane,
            pixel * 2,
            2,
            littleEndian);
    }
    return plane;
}

private byte[] createColorPlane(
    ColorProcessor processor)
{
    int planeSize =
        processor.getWidth() *
        processor.getHeight();
    byte[][] channels =
        new byte[3][planeSize];

    processor.getRGB(
        channels[0],
        channels[1],
        channels[2]);

    byte[] plane = new byte[3 * planeSize];
    System.arraycopy(
        channels[0], 0, plane, 0, planeSize);
    System.arraycopy(
        channels[1], 0, plane, planeSize, planeSize);
    System.arraycopy(
        channels[2], 0, plane,
        2 * planeSize, planeSize);
    return plane;
}

private int getOutputFileIndex(
    int plane,
    int stackSize,
    boolean writeStack,
    OutputPlan plan,
    ExportOptions options)
{
    if (!writeStack) {
        return 0;
    }

    int[] coordinates =
        FormatTools.getZCTCoords(
            ORDER,
            plan.sizeZ,
            plan.sizeC,
            plan.sizeT,
            stackSize,
            plane);

    int fileZ = Boolean.TRUE.equals(options.splitZ)
        ? plan.sizeZ : 1;
    int fileC = Boolean.TRUE.equals(options.splitC)
        ? plan.sizeC : 1;
    int fileT = Boolean.TRUE.equals(options.splitT)
        ? plan.sizeT : 1;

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
        fileZ,
        fileC,
        fileT,
        fileZ * fileC * fileT,
        coordinates[0],
        coordinates[1],
        coordinates[2]);
}

private void applyLookupTable(
    IFormatWriter writer,
    ImageProcessor processor,
    LUT[] luts,
    int plane,
    int stackSize,
    OutputPlan plan,
    ExportOptions options,
    int pixelType,
    boolean littleEndian)
{
    if (processor.isDefaultLut() ||
        Boolean.TRUE.equals(options.noLookupTables))
    {
        return;
    }

    int channel = FormatTools.getZCTCoords(
        ORDER,
        plan.sizeZ,
        plan.sizeC,
        plan.sizeT,
        stackSize,
        plane)[1];

    if (channel < 0 ||
        channel >= luts.length ||
        luts[channel] == null)
    {
        writer.setColorModel(
            processor.getColorModel());
        return;
    }

    int bytesPerPixel =
        FormatTools.getBytesPerPixel(pixelType);
    if (bytesPerPixel == 1) {
        writer.setColorModel(luts[channel]);
    }
    else if (bytesPerPixel == 2) {
        writer.setColorModel(
            create16BitColorModel(
                luts[channel], littleEndian));
    }
}

private Index16ColorModel create16BitColorModel(
    LUT source, boolean littleEndian)
{
    int sourceSize = source.getMapSize();
    byte[][] sourceLut =
        new byte[3][sourceSize];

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