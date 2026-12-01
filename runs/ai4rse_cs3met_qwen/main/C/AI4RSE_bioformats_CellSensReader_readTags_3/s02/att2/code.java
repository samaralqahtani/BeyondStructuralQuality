private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (shouldSkipTagProcessing(header, tagCount, vsi)) return;

        vsi.seek(header.fp + header.dataFieldOffset);
        processTags(vsi, populateMetadata, tagPrefix, tagCount, header.fp);
    }
    catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private TagContainerHeader readTagContainerHeader(RandomAccessInputStream vsi) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + 24 >= vsi.length()) {
        return null;
    }
    
    LOGGER.debug("reading tag container data from {}", fp);
    int headerSize = vsi.readShort();
    int version = vsi.readShort();
    int volumeVersion = vsi.readInt();
    long dataFieldOffset = vsi.readLong();
    int flags = vsi.readInt();
    vsi.skipBytes(4);
    
    logHeaderDetails(headerSize, version, volumeVersion, dataFieldOffset, flags);
    
    return new TagContainerHeader(fp, headerSize, version, volumeVersion, dataFieldOffset, flags);
}

private void logHeaderDetails(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags) {
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);
}

private boolean shouldSkipTagProcessing(TagContainerHeader header, int tagCount, RandomAccessInputStream vsi) throws IOException {
    return header.fp + header.dataFieldOffset < 0 || 
           header.fp + header.dataFieldOffset >= vsi.length() || 
           tagCount > vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, int tagCount, long headerFp) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagField field = readTagField(vsi, i);
        if (field == null) return;

        updateMetadataIndex(field.tag);
        ensurePyramidCapacity();
        
        processTagByType(vsi, populateMetadata, tagPrefix, field);

        if (shouldExitProcessing(field.nextField, field.tag)) {
            handleExitProcessing(headerFp, field.dataSize, vsi);
            return;
        }

        if (isValidSeekPosition(headerFp, field.nextField, vsi)) {
            vsi.seek(headerFp + field.nextField);
        } else {
            break;
        }
    }
}

private void ensurePyramidCapacity() {
    while (metadataIndex >= pyramids.size()) {
        pyramids.add(new Pyramid());
    }
}

private void processTagByType(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, TagField field) throws IOException {
    if (field.extendedField && field.realType == NEW_VOLUME_HEADER) {
        processExtendedVolumeHeader(vsi, populateMetadata, field);
    }
    else if (field.extendedField && (field.realType == PROPERTY_SET_VOLUME || field.realType == NEW_MDIM_VOLUME_HEADER)) {
        processPropertySetVolume(vsi, tagPrefix, field);
    }
    else {
        processRegularTag(vsi, populateMetadata, tagPrefix, field);
    }
}

private TagField readTagField(RandomAccessInputStream vsi, int index) throws IOException {
    long fp = vsi.getFilePointer();
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();
    
    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
        new Object[]{index, fieldType, tag, nextField, dataSize});

    TagFieldComponents components = extractFieldComponents(fieldType);
    int realType = fieldType & 0xffffff;
    int secondTag = -1;

    if (components.extraTag) {
        secondTag = vsi.readInt();
    }
    
    logFieldComponents(components, realType);

    if (shouldSkipNegativeTag(tag, dataSize, vsi)) {
        return null;
    }

    return new TagField(fp, fieldType, tag, nextField, dataSize, realType, secondTag, 
                       components.extraTag, components.extendedField, components.inlineData, 
                       components.array, components.newVolume);
}

private TagFieldComponents extractFieldComponents(int fieldType) {
    boolean extraTag = ((fieldType & 0x8000000) >> 27) == 1;
    boolean extendedField = ((fieldType & 0x10000000) >> 28) == 1;
    boolean inlineData = ((fieldType & 0x40000000) >> 30) == 1;
    boolean array = (!inlineData && !extendedField) && ((fieldType & 0x20000000) >> 29) == 1;
    boolean newVolume = ((fieldType & 0x80000000) >> 31) == 1;
    
    return new TagFieldComponents(extraTag, extendedField, inlineData, array, newVolume);
}

private void logFieldComponents(TagFieldComponents components, int realType) {
    LOGGER.debug("  inlineData = {}", components.inlineData);
    LOGGER.debug("  extraTag = {}", components.extraTag);
    LOGGER.debug("  extendedField = {}", components.extendedField);
    LOGGER.debug("  realType = {}", realType);
}

private boolean shouldSkipNegativeTag(int tag, int dataSize, RandomAccessInputStream vsi) throws IOException {
    if (tag < 0) {
        if (dataSize + vsi.getFilePointer() < vsi.length()) {
            vsi.skipBytes(dataSize);
        }
        return true;
    }
    return false;
}

private void updateMetadataIndex(int tag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    }
    else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tag;
}

private void processExtendedVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, TagField field) throws IOException {
    handleDimensionDescriptionVolume(field.tag, field.secondTag);
    
    long endPointer = vsi.getFilePointer() + field.dataSize;
    processNestedTags(vsi, populateMetadata, field.tag, endPointer);
    
    if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
        resetDimensionPropertiesState();
    }
}

private void handleDimensionDescriptionVolume(int tag, int secondTag) {
    if (tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = secondTag;
        inDimensionProperties = true;
    }
}

private void processNestedTags(RandomAccessInputStream vsi, boolean populateMetadata, int tag, long endPointer) throws IOException {
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
}

private void resetDimensionPropertiesState() {
    inDimensionProperties = false;
    foundChannelTag = false;
}

private void processPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, TagField field) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = getVolumeNameForPropertySet(field, tagPrefix);
    readTags(vsi, field.tag != 2037, tagName);
}

private String getVolumeNameForPropertySet(TagField field, String tagPrefix) {
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        return getSpecialVolumeName(field.tag);
    }
    
    return tagName;
}

private String getSpecialVolumeName(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private void processRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, TagField field) throws IOException {
    TagProcessingContext context = createTagProcessingContext(vsi, populateMetadata, tagPrefix, field);
    
    if (!field.inlineData && field.dataSize > 0) {
        context.value = readTagValue(context.vsi, field, context.pyramid);
    }

    updatePyramidMetadataFromContext(context);
    processSpecialTagConversions(context);
    handleExpectETSTag(context);
    storeMetadataIfRequired(context);
    
    context.storedValue = context.value;
    processDimensionProperties(context.field, context.storedValue);
}

private TagProcessingContext createTagProcessingContext(RandomAccessInputStream vsi, boolean populateMetadata, 
                                                        String tagPrefix, TagField field) {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);
    return new TagProcessingContext(vsi, populateMetadata, tagPrefix, field, tagName, value, pyramid);
}

private String readTagValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
    switch (field.realType) {
        case CHAR:
        case UCHAR:
            return String.valueOf(vsi.read());
        case SHORT:
        case USHORT:
            return String.valueOf(vsi.readShort());
        case INT:
        case UINT:
        case DWORD:
        case FIELD_TYPE:
        case MEM_MODEL:
        case COLOR_SPACE:
            return String.valueOf(vsi.readInt());
        case LONG:
        case ULONG:
        case TIMESTAMP:
            return String.valueOf(vsi.readLong());
        case FLOAT:
            return String.valueOf(vsi.readFloat());
        case DOUBLE:
        case DATE:
            return String.valueOf(vsi.readDouble());
        case BOOLEAN:
            return String.valueOf(vsi.readBoolean());
        case TCHAR:
        case UNICODE_TCHAR:
            return readStringTagValue(vsi, field, pyramid);
        case INT_2:
        case INT_INTERVAL:
        case INT_ARRAY_2:
        case INT_3:
        case INT_ARRAY_3:
        case INT_4:
        case INT_RECT:
        case INT_ARRAY_4:
        case INT_ARRAY_5:
        case DIM_INDEX_1:
        case DIM_INDEX_2:
        case VOLUME_INDEX:
        case PIXEL_INFO_TYPE:
            return readIntegerArrayTagValue(vsi, field, pyramid);
        case COMPLEX:
        case DOUBLE_2:
        case DOUBLE_INTERVAL:
        case DOUBLE_ARRAY_2:
        case DOUBLE_3:
        case DOUBLE_ARRAY_3:
        case DOUBLE_4:
        case DOUBLE_RECT:
        case DOUBLE_2_2:
        case DOUBLE_3_3:
        case DOUBLE_4_4:
            return readDoubleArrayTagValue(vsi, field, pyramid);
        case RGB:
            return readRGBTagValue(vsi);
        case BGR:
            return readBGRTagValue(vsi);
        default:
            return " ";
    }
}

private String readStringTagValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
    String value = vsi.readString(field.dataSize);
    value = DataTools.stripString(value);
    updatePyramidWithStringValue(field.tag, value, pyramid);
    return value;
}

private void updatePyramidWithStringValue(int tag, String value, Pyramid pyramid) {
    if (pyramid == null) return;
    
    if (tag == CHANNEL_NAME) {
        pyramid.channelNames.add(value);
    }
    else if (tag == STACK_NAME && !value.equals("0") && pyramid.name == null) {
        pyramid.name = value;
    }
}

private String readIntegerArrayTagValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
    int nIntValues = field.dataSize / 4;
    int[] intValues = new int[nIntValues];
    
    for (int v = 0; v < nIntValues; v++) {
        intValues[v] = vsi.readInt();
    }
    
    String value = formatIntegerArray(intValues);
    updatePyramidWithIntArray(field.tag, intValues, pyramid);
    
    return value;
}

private String formatIntegerArray(int[] values) {
    if (values.length == 1) {
        return String.valueOf(values[0]);
    }
    
    StringBuilder sb = new StringBuilder();
    sb.append("(");
    for (int i = 0; i < values.length; i++) {
        sb.append(values[i]);
        if (i < values.length - 1) {
            sb.append(", ");
        }
    }
    sb.append(")");
    return sb.toString();
}

private void updatePyramidWithIntArray(int tag, int[] intValues, Pyramid pyramid) {
    if (pyramid == null) return;
    
    if (tag == IMAGE_BOUNDARY && pyramid.width == null && intValues.length >= 4) {
        pyramid.width = intValues[2];
        pyramid.height = intValues[3];
    }
    else if (tag == TILE_ORIGIN && intValues.length >= 2) {
        pyramid.tileOriginX = intValues[0];
        pyramid.tileOriginY = intValues[1];
    }
}

private String readDoubleArrayTagValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
    int nDoubleValues = field.dataSize / 8;
    double[] doubleValues = new double[nDoubleValues];
    
    for (int v = 0; v < nDoubleValues; v++) {
        doubleValues[v] = vsi.readDouble();
    }
    
    String value = formatDoubleArray(doubleValues);
    updatePyramidWithDoubleArray(field, doubleValues, pyramid, value);
    
    return value;
}

private String formatDoubleArray(double[] values) {
    if (values.length == 1) {
        return String.valueOf(values[0]);
    }
    
    StringBuilder sb = new StringBuilder();
    sb.append("(");
    for (int i = 0; i < values.length; i++) {
        sb.append(values[i]);
        if (i < values.length - 1) {
            sb.append(", ");
        }
    }
    sb.append(")");
    return sb.toString();
}

private void updatePyramidWithDoubleArray(TagField field, double[] doubleValues, Pyramid pyramid, String tagPrefix) {
    if (pyramid == null) return;
    
    if (field.tag == RWC_FRAME_SCALE && pyramid.physicalSizeX == null && doubleValues.length >= 2) {
        pyramid.physicalSizeX = doubleValues[0];
        pyramid.physicalSizeY = doubleValues[1];
    }
    else if (field.tag == RWC_FRAME_ORIGIN && pyramid.originX == null && doubleValues.length >= 2) {
        pyramid.originX = doubleValues[0];
        pyramid.originY = doubleValues[1];
    }
    else if (field.tag == VALUE && "Calibration Function ".equals(this.tagPrefix) && 
             field.realType == DOUBLE_2 && doubleValues.length >= 4 && (doubleValues.length % 2) == 0) {
        processCalibrationFunction(doubleValues);
    }
}

private void processCalibrationFunction(double[] doubleValues) {
    int nPairs = doubleValues.length / 2;
    double rawFirst = doubleValues[0];
    double calFirst = doubleValues[1];
    double rawLast = doubleValues[2 * (nPairs - 1)];
    double calLast = doubleValues[2 * (nPairs - 1) + 1];
    double dRaw = rawLast - rawFirst;
    
    if (Math.abs(dRaw) > Constants.EPSILON) {
        double slope = (calLast - calFirst) / dRaw;
        addGlobalMeta("Calibration Function Slope", slope);
        addGlobalMeta("Calibration Function Origin", calFirst);
        addGlobalMeta("Calibration Function Final", calLast);
        addGlobalMeta("Calibration Function NPoints", nPairs);
    }
}

private String readRGBTagValue(RandomAccessInputStream vsi) throws IOException {
    int red = vsi.read();
    int green = vsi.read();
    int blue = vsi.read();
    return String.format("red = %d, green = %d, blue = %d", red, green, blue);
}

private String readBGRTagValue(RandomAccessInputStream vsi) throws IOException {
    int blue = vsi.read();
    int green = vsi.read();
    int red = vsi.read();
    return String.format("red = %d, green = %d, blue = %d", red, green, blue);
}

private void updatePyramidMetadataFromContext(TagProcessingContext context) {
    if (context.pyramid == null) return;
    
    try {
        updateSpecificPyramidMetadata(context);
    }
    catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + context.field.tag, e);
    }
}

private void updateSpecificPyramidMetadata(TagProcessingContext context) {
    switch (context.field.tag) {
        case STACK_TYPE:
            context.value = getStackType(context.value);
            break;
        case DEVICE_SUBTYPE:
            updateDeviceSubtype(context);
            break;
        case DEVICE_ID:
            context.pyramid.deviceIDs.add(context.value);
            break;
        case DEVICE_NAME:
            context.pyramid.deviceNames.add(context.value);
            break;
        case DEVICE_MANUFACTURER:
            context.pyramid.deviceManufacturers.add(context.value);
            break;
        case EXPOSURE_TIME:
            updateExposureTime(context);
            break;
        case CREATION_TIME:
            updateCreationTime(context);
            break;
        case REFRACTIVE_INDEX:
            context.pyramid.refractiveIndex = DataTools.parseDouble(context.value);
            break;
        case OBJECTIVE_MAG:
            context.pyramid.magnification = DataTools.parseDouble(context.value);
            break;
        case NUMERICAL_APERTURE:
            context.pyramid.numericalAperture = DataTools.parseDouble(context.value);
            break;
        case WORKING_DISTANCE:
            context.pyramid.workingDistance = DataTools.parseDouble(context.value);
            break;
        case OBJECTIVE_NAME:
            context.pyramid.objectiveNames.add(context.value);
            break;
        case OBJECTIVE_TYPE:
            context.pyramid.objectiveTypes.add(Integer.parseInt(context.value));
            break;
        case BIT_DEPTH:
            context.pyramid.bitDepth = Integer.parseInt(context.value);
            break;
        case X_BINNING:
            context.pyramid.binningX = Integer.parseInt(context.value);
            break;
        case Y_BINNING:
            context.pyramid.binningY = Integer.parseInt(context.value);
            break;
        case CAMERA_GAIN:
            context.pyramid.gain = DataTools.parseDouble(context.value);
            break;
        case CAMERA_OFFSET:
            context.pyramid.offset = DataTools.parseDouble(context.value);
            break;
        case RED_GAIN:
            context.pyramid.redGain = DataTools.parseDouble(context.value);
            break;
        case GREEN_GAIN:
            context.pyramid.greenGain = DataTools.parseDouble(context.value);
            break;
        case BLUE_GAIN:
            context.pyramid.blueGain = DataTools.parseDouble(context.value);
            break;
        case RED_OFFSET:
            context.pyramid.redOffset = DataTools.parseDouble(context.value);
            break;
        case GREEN_OFFSET:
            context.pyramid.greenOffset = DataTools.parseDouble(context.value);
            break;
        case BLUE_OFFSET:
            context.pyramid.blueOffset = DataTools.parseDouble(context.value);
            break;
        case DEFAULT_BACKGROUND_COLOR:
            context.pyramid.fillColor = Byte.parseByte(context.value);
            break;
        case VALUE:
            updateValueTag(context);
            break;
    }
}

private void updateDeviceSubtype(TagProcessingContext context) {
    context.value = getDeviceSubtype(context.value);
    context.pyramid.deviceTypes.add(context.value);
}

private void updateExposureTime(TagProcessingContext context) {
    long exposureTime = Long.parseLong(context.value);
    if (context.tagPrefix.length() == 0) {
        context.pyramid.exposureTimes.add(exposureTime);
    } else {
        context.pyramid.defaultExposureTime = exposureTime;
        context.pyramid.otherExposureTimes.add(exposureTime);
    }
}

private void updateCreationTime(TagProcessingContext context) {
    if (context.pyramid.acquisitionTime == null) {
        context.pyramid.acquisitionTime = Long.parseLong(context.value);
    }
}

private void updateValueTag(TagProcessingContext context) {
    double parsedValue = DataTools.parseDouble(context.value);
    if (context.tagPrefix.equals("Channel Wavelength ")) {
        context.pyramid.channelWavelengths.add(parsedValue);
    }
    else if (context.tagPrefix.startsWith("Objective Working Distance")) {
        context.pyramid.workingDistance = parsedValue;
    }
    else if (context.tagPrefix.equals("Z start position")) {
        context.pyramid.zStart = parsedValue;
    }
    else if (context.tagPrefix.equals("Z increment")) {
        context.pyramid.zIncrement = parsedValue;
    }
    else if (context.tagPrefix.equals("Z value")) {
        context.pyramid.zValues.add(parsedValue);
    }
    else if (context.tagPrefix.equals("Timestamp ")) {
        context.pyramid.tValues.add(parsedValue);
    }
}

private void processSpecialTagConversions(TagProcessingContext context) {
    if (context.field.tag == DOCUMENT_TIME || context.field.tag == CREATION_TIME) {
        context.value = DateTools.convertDate(Long.parseLong(context.value) * 1000, DateTools.UNIX);
    }
}

private void handleExpectETSTag(TagProcessingContext context) {
    if (context.field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(context.value) == 1;
    }
}

private void storeMetadataIfRequired(TagProcessingContext context) {
    if (context.tagName != null && context.populateMetadata) {
        storeMetadata(context.tagPrefix, context.tagName, context.value, context.field);
    }
}

private void storeMetadata(String tagPrefix, String tagName, String value, TagField field) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    }
    else if (field.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
    
    updateCounters(tagPrefix, tagName);
}

private void updateCounters(String tagPrefix, String tagName) {
    String fullName = tagPrefix + tagName;
    if ("Channel Wavelength Value".equals(fullName)) {
        channelCount++;
    }
    else if ("Z valueValue".equals(fullName)) {
        zCount++;
    }
}

private void processDimensionProperties(TagField field, String storedValue) {
    if (!inDimensionProperties) return;
    
    Pyramid p = pyramids.get(metadataIndex);
    processDimensionMapping(field, storedValue, p);
}

private void processDimensionMapping(TagField field, String storedValue, Pyramid p) {
    if (field.tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("Z", dimensionTag);
    }
    else if ((field.tag == TIME_START || field.tag == DIMENSION_VALUE_ID) &&
             !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("T", dimensionTag);
    }
    else if (field.tag == LAMBDA_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("L", dimensionTag);
    }
    else if (field.tag == CHANNEL_PROPERTIES && foundChannelTag &&
             !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("C", dimensionTag);
    }
    else if (field.tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    }
    else if (field.tag == DIMENSION_MEANING && storedValue != null) {
        processDimensionMeaning(storedValue, p);
    }
}

private void processDimensionMeaning(String storedValue, Pyramid p) {
    try {
        int dimension = Integer.parseInt(storedValue);
        mapDimensionToAxis(dimension, p);
    }
    catch (NumberFormatException e) {
        LOGGER.debug("Could not parse dimension value: " + storedValue, e);
    }
}

private void mapDimensionToAxis(int dimension, Pyramid p) {
    switch (dimension) {
        case Z:
            p.dimensionOrdering.put("Z", dimensionTag);
            break;
        case T:
            p.dimensionOrdering.put("T", dimensionTag);
            break;
        case LAMBDA:
            p.dimensionOrdering.put("L", dimensionTag);
            break;
        case C:
            p.dimensionOrdering.put("C", dimensionTag);
            break;
        case PHASE:
            p.dimensionOrdering.put("P", dimensionTag);
            break;
        default:
            throw new RuntimeException("Invalid dimension: " + dimension);
    }
}

private boolean shouldExitProcessing(long nextField, int tag) {
    return nextField == 0 || tag == -494804095;
}

private void handleExitProcessing(long headerFp, int dataSize, RandomAccessInputStream vsi) throws IOException {
    if (headerFp + dataSize + 32 < vsi.length() && headerFp + dataSize >= 0) {
        vsi.seek(headerFp + dataSize + 32);
    }
}

private boolean isValidSeekPosition(long headerFp, long nextField, RandomAccessInputStream vsi) throws IOException {
    return headerFp + nextField < vsi.length() && headerFp + nextField >= 0;
}

// Helper classes to encapsulate data
private static class TagContainerHeader {
    final long fp;
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;
    
    TagContainerHeader(long fp, int headerSize, int version, int volumeVersion, 
                      long dataFieldOffset, int flags) {
        this.fp = fp;
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
    }
}

private static class TagFieldComponents {
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    
    TagFieldComponents(boolean extraTag, boolean extendedField, boolean inlineData, boolean array, boolean newVolume) {
        this.extraTag = extraTag;
        this.extendedField = extendedField;
        this.inlineData = inlineData;
        this.array = array;
        this.newVolume = newVolume;
    }
}

private static class TagField {
    final long fp;
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final int realType;
    final int secondTag;
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    
    TagField(long fp, int fieldType, int tag, long nextField, int dataSize, int realType,
             int secondTag, boolean extraTag, boolean extendedField, boolean inlineData,
             boolean array, boolean newVolume) {
        this.fp = fp;
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.realType = realType;
        this.secondTag = secondTag;
        this.extraTag = extraTag;
        this.extendedField = extendedField;
        this.inlineData = inlineData;
        this.array = array;
        this.newVolume = newVolume;
    }
}

private static class TagProcessingContext {
    final RandomAccessInputStream vsi;
    final boolean populateMetadata;
    final String tagPrefix;
    final TagField field;
    final String tagName;
    String value;
    final Pyramid pyramid;
    String storedValue;
    
    TagProcessingContext(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, 
                        TagField field, String tagName, String value, Pyramid pyramid) {
        this.vsi = vsi;
        this.populateMetadata = populateMetadata;
        this.tagPrefix = tagPrefix;
        this.field = field;
        this.tagName = tagName;
        this.value = value;
        this.pyramid = pyramid;
        this.storedValue = null;
    }
}