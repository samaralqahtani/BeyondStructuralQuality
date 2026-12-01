private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerContext context = initializeTagContainer(vsi);
        if (context == null) return;

        processTagFields(vsi, populateMetadata, tagPrefix, context);
    } catch (Exception e) {
        handleTagReadingException(e);
    }
}

private TagContainerContext initializeTagContainer(RandomAccessInputStream vsi) throws IOException {
    long filePosition = vsi.getFilePointer();
    if (filePosition + 24 >= vsi.length()) {
        return null;
    }

    logTagContainerDetails(filePosition);
    TagContainerHeader header = readTagContainerHeader(vsi);
    int tagCount = header.flags & 0xfffffff;

    if (isInvalidTagCount(header, tagCount, vsi)) {
        return null;
    }

    vsi.seek(filePosition + header.dataFieldOffset);
    if (vsi.getFilePointer() >= vsi.length()) {
        return null;
    }

    logTagProcessingStart(tagCount, vsi);
    return new TagContainerContext(filePosition, tagCount);
}

private void logTagContainerDetails(long filePosition) {
    LOGGER.debug("reading tag container data from {}", filePosition);
}

private TagContainerHeader readTagContainerHeader(RandomAccessInputStream vsi) throws IOException {
    int headerSize = vsi.readShort();
    int version = vsi.readShort();
    int volumeVersion = vsi.readInt();
    long dataFieldOffset = vsi.readLong();
    int flags = vsi.readInt();
    vsi.skipBytes(4);

    logHeaderValues(headerSize, version, volumeVersion, dataFieldOffset, flags);
    return new TagContainerHeader(headerSize, version, volumeVersion, dataFieldOffset, flags);
}

private void logHeaderValues(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags) {
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);
}

private boolean isInvalidTagCount(TagContainerHeader header, int tagCount, RandomAccessInputStream vsi) {
    return header.filePosition + header.dataFieldOffset < 0 || tagCount > vsi.length();
}

private void logTagProcessingStart(int tagCount, RandomAccessInputStream vsi) {
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());
}

private void processTagFields(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix,
                              TagContainerContext context) throws IOException {
    for (int i = 0; i < context.tagCount; i++) {
        if (shouldBreakTagLoop(vsi, context)) {
            break;
        }

        TagField field = readNextTagField(vsi, i);
        if (field == null) {
            continue;
        }

        updateMetadataIndex(field.tag);
        ensurePyramidCapacity();

        if (field.isExtendedNewVolumeHeader()) {
            processExtendedNewVolumeHeader(vsi, populateMetadata, tagPrefix, field, context);
        } else if (field.isExtendedPropertySetVolume()) {
            processExtendedPropertySetVolume(vsi, field, tagPrefix);
        } else {
            processRegularTagField(vsi, populateMetadata, tagPrefix, field, context);
        }

        if (shouldTerminateProcessing(field, context, vsi)) {
            return;
        }

        if (!seekToNextField(context.containerStartPos, field.nextField, vsi)) {
            break;
        }
    }
}

private boolean shouldBreakTagLoop(RandomAccessInputStream vsi, TagContainerContext context) throws IOException {
    return vsi.getFilePointer() + 16 >= vsi.length();
}

private TagField readNextTagField(RandomAccessInputStream vsi, int index) throws IOException {
    TagField field = TagField.readFromStream(vsi, index);
    if (field.tag < 0) {
        skipNegativeTagData(vsi, field);
        return null;
    }
    return field;
}

private void skipNegativeTagData(RandomAccessInputStream vsi, TagField field) throws IOException {
    if (!field.inlineData && field.dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(field.dataSize);
    }
}

private void updateMetadataIndex(int tag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    } else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tag;
}

private void ensurePyramidCapacity() {
    while (metadataIndex >= pyramids.size()) {
        pyramids.add(new Pyramid());
    }
}

private void processExtendedNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata,
                                            String tagPrefix, TagField field, TagContainerContext context)
        throws IOException {
    handleDimensionDescriptionVolume(field);
    processNestedTags(vsi, populateMetadata, field, context);
    resetDimensionFlags(field);
}

private void handleDimensionDescriptionVolume(TagField field) {
    if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = field.secondTag;
        inDimensionProperties = true;
    }
}

private void processNestedTags(RandomAccessInputStream vsi, boolean populateMetadata, TagField field,
                               TagContainerContext context) throws IOException {
    long endPointer = vsi.getFilePointer() + field.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(field.tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
}

private void resetDimensionFlags(TagField field) {
    if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void processExtendedPropertySetVolume(RandomAccessInputStream vsi, TagField field, String tagPrefix)
        throws IOException {
    long start = vsi.getFilePointer();
    String tagName = getExtendedPropertyTagName(field, tagPrefix);
    readTags(vsi, field.tag != 2037, tagName);
}

private String getExtendedPropertyTagName(TagField field, String tagPrefix) {
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ?
            getVolumeName(field.tag) : tagPrefix;
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        return getSpecializedVolumeName(field.tag);
    }
    return tagName;
}

private String getSpecializedVolumeName(int tag) {
    switch (tag) {
        case Z_START:
            return "Z start position";
        case Z_INCREMENT:
            return "Z increment";
        case Z_VALUE:
            return "Z value";
        default:
            return "";
    }
}

private void processRegularTagField(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix,
                                    TagField field, TagContainerContext context) throws IOException {
    TagFieldValueProcessor processor = new TagFieldValueProcessor(this, vsi, populateMetadata, tagPrefix, field);
    processor.processTagValue();
}

private boolean shouldTerminateProcessing(TagField field, TagContainerContext context, RandomAccessInputStream vsi) {
    return field.nextField == 0 || field.tag == -494804095 ||
            (context.containerStartPos + field.dataSize + 32 < vsi.length() &&
                    context.containerStartPos + field.dataSize >= 0);
}

private boolean seekToNextField(long containerStartPos, long nextField, RandomAccessInputStream vsi) throws IOException {
    if (containerStartPos + nextField < vsi.length() && containerStartPos + nextField >= 0) {
        vsi.seek(containerStartPos + nextField);
        return true;
    }
    return false;
}

private void handleTagReadingException(Exception e) {
    LOGGER.debug("Failed to read all tags", e);
}

// Helper classes
private static class TagContainerContext {
    final long containerStartPos;
    final int tagCount;

    TagContainerContext(long containerStartPos, int tagCount) {
        this.containerStartPos = containerStartPos;
        this.tagCount = tagCount;
    }
}

private static class TagContainerHeader {
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;
    final long filePosition;

    TagContainerHeader(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
        this.filePosition = 0; // This would need to be passed in if needed
    }
}

private static class TagField {
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    final int realType;
    final int secondTag;
    final int index;

    TagField(int fieldType, int tag, long nextField, int dataSize, boolean extraTag,
             boolean extendedField, boolean inlineData, boolean array, boolean newVolume,
             int realType, int secondTag, int index) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.extraTag = extraTag;
        this.extendedField = extendedField;
        this.inlineData = inlineData;
        this.array = array;
        this.newVolume = newVolume;
        this.realType = realType;
        this.secondTag = secondTag;
        this.index = index;
    }

    static TagField readFromStream(RandomAccessInputStream vsi, int index) throws IOException {
        int fieldType = vsi.readInt();
        int tag = vsi.readInt();
        long nextField = vsi.readInt() & 0xffffffffL;
        int dataSize = vsi.readInt();

        boolean extraTag = ((fieldType & 0x8000000) >> 27) == 1;
        boolean extendedField = ((fieldType & 0x10000000) >> 28) == 1;
        boolean inlineData = ((fieldType & 0x40000000) >> 30) == 1;
        boolean array = (!inlineData && !extendedField) && ((fieldType & 0x20000000) >> 29) == 1;
        boolean newVolume = ((fieldType & 0x80000000) >> 31) == 1;
        int realType = fieldType & 0xffffff;
        int secondTag = -1;

        if (extraTag) {
            secondTag = vsi.readInt();
        }

        logFieldDetails(index, fieldType, tag, nextField, dataSize, inlineData, extraTag, extendedField, realType);
        return new TagField(fieldType, tag, nextField, dataSize, extraTag, extendedField,
                inlineData, array, newVolume, realType, secondTag, index);
    }

    private static void logFieldDetails(int index, int fieldType, int tag, long nextField, int dataSize,
                                        boolean inlineData, boolean extraTag, boolean extendedField, int realType) {
        LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
                new Object[]{index, fieldType, tag, nextField, dataSize});
        LOGGER.debug("  inlineData = {}", inlineData);
        LOGGER.debug("  extraTag = {}", extraTag);
        LOGGER.debug("  extendedField = {}", extendedField);
        LOGGER.debug("  realType = {}", realType);
    }

    boolean isExtendedNewVolumeHeader() {
        return extendedField && realType == NEW_VOLUME_HEADER;
    }

    boolean isExtendedPropertySetVolume() {
        return extendedField && (realType == PROPERTY_SET_VOLUME || realType == NEW_MDIM_VOLUME_HEADER);
    }
}

private static class TagFieldValueProcessor {
    private final CellSensReader reader;
    private final RandomAccessInputStream vsi;
    private final boolean populateMetadata;
    private final String tagPrefix;
    private final TagField field;
    private String value;
    private String storedValue;
    private Pyramid pyramid;

    TagFieldValueProcessor(CellSensReader reader, RandomAccessInputStream vsi, boolean populateMetadata,
                           String tagPrefix, TagField field) {
        this.reader = reader;
        this.vsi = vsi;
        this.populateMetadata = populateMetadata;
        this.tagPrefix = tagPrefix;
        this.field = field;
    }

    void processTagValue() throws IOException {
        initializeProcessingState();
        readTagValueIfNecessary();
        updatePyramidFromTag();
        convertTimestampIfNeeded();
        updateExternalFileFlag();
        storeMetadataIfRequired();
        updateDimensionOrderingIfActive();
    }

    private void initializeProcessingState() {
        value = field.inlineData ? String.valueOf(field.dataSize) : " ";
        pyramid = reader.metadataIndex < 0 ? null : reader.pyramids.get(reader.metadataIndex);
        storedValue = null;
    }

    private void readTagValueIfNecessary() throws IOException {
        if (!field.inlineData && field.dataSize > 0) {
            value = readTagValue();
            storedValue = value;
        }
    }

    private String readTagValue() throws IOException {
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
                return readTextValue();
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
                return readIntegerArrayValue();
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
                return readDoubleArrayValue();
            case RGB:
                return readRGBValue();
            case BGR:
                return readBGRValue();
            default:
                return " ";
        }
    }

    private String readTextValue() throws IOException {
        String result = vsi.readString(field.dataSize);
        result = DataTools.stripString(result);

        if (field.tag == reader.CHANNEL_NAME) {
            if (pyramid != null) {
                pyramid.channelNames.add(result);
            }
        } else if (field.tag == reader.STACK_NAME && !result.equals("0")) {
            if (pyramid != null && pyramid.name == null) {
                pyramid.name = result;
            }
        }
        return result;
    }

    private String readIntegerArrayValue() throws IOException {
        int nValues = field.dataSize / 4;
        int[] values = new int[nValues];
        StringBuilder sb = new StringBuilder();

        if (nValues > 1) {
            sb.append("(");
        }

        for (int i = 0; i < nValues; i++) {
            values[i] = vsi.readInt();
            sb.append(values[i]);
            if (i < nValues - 1) {
                sb.append(", ");
            }
        }

        if (nValues > 1) {
            sb.append(")");
        }

        String result = sb.toString();
        updatePyramidWithIntegerArray(values, result);
        return result;
    }

    private void updatePyramidWithIntegerArray(int[] values, String result) {
        if (field.tag == reader.IMAGE_BOUNDARY) {
            if (pyramid != null && pyramid.width == null) {
                pyramid.width = values[2];
                pyramid.height = values[3];
            }
        } else if (field.tag == reader.TILE_ORIGIN) {
            if (pyramid != null) {
                pyramid.tileOriginX = values[0];
                pyramid.tileOriginY = values[1];
            }
        }
    }

    private String readDoubleArrayValue() throws IOException {
        int nValues = field.dataSize / 8;
        double[] values = new double[nValues];
        StringBuilder sb = new StringBuilder();

        if (nValues > 1) {
            sb.append("(");
        }

        for (int i = 0; i < nValues; i++) {
            values[i] = vsi.readDouble();
            sb.append(values[i]);
            if (i < nValues - 1) {
                sb.append(", ");
            }
        }

        if (nValues > 1) {
            sb.append(')');
        }

        String result = sb.toString();
        processDoubleArrayResult(values, nValues, result);
        return result;
    }

    private void processDoubleArrayResult(double[] values, int nValues, String result) {
        if (field.tag == reader.RWC_FRAME_SCALE) {
            if (pyramid != null && pyramid.physicalSizeX == null) {
                pyramid.physicalSizeX = values[0];
                pyramid.physicalSizeY = values[1];
            }
        } else if (field.tag == reader.RWC_FRAME_ORIGIN) {
            if (pyramid != null && pyramid.originX == null) {
                pyramid.originX = values[0];
                pyramid.originY = values[1];
            }
        } else if (field.tag == reader.VALUE && "Calibration Function ".equals(tagPrefix)
                && field.realType == reader.DOUBLE_2 && nValues >= 4 && (nValues % 2) == 0) {
            processCalibrationFunction(values, nValues);
        }
    }

    private void processCalibrationFunction(double[] values, int nValues) {
        int nPairs = nValues / 2;
        double rawFirst = values[0];
        double calFirst = values[1];
        double rawLast = values[2 * (nPairs - 1)];
        double calLast = values[2 * (nPairs - 1) + 1];
        double dRaw = rawLast - rawFirst;

        if (Math.abs(dRaw) > Constants.EPSILON) {
            double slope = (calLast - calFirst) / dRaw;
            reader.addGlobalMeta("Calibration Function Slope", slope);
            reader.addGlobalMeta("Calibration Function Origin", calFirst);
            reader.addGlobalMeta("Calibration Function Final", calLast);
            reader.addGlobalMeta("Calibration Function NPoints", nPairs);
        }
    }

    private String readRGBValue() throws IOException {
        int red = vsi.read();
        int green = vsi.read();
        int blue = vsi.read();
        return "red = " + red + ", green = " + green + ", blue = " + blue;
    }

    private String readBGRValue() throws IOException {
        int blue = vsi.read();
        int green = vsi.read();
        int red = vsi.read();
        return "red = " + red + ", green = " + green + ", blue = " + blue;
    }

    private void updatePyramidFromTag() {
        if (reader.metadataIndex >= 0) {
            try {
                updatePyramidWithTagValue();
            } catch (NumberFormatException e) {
                LOGGER.debug("Could not parse tag " + field.tag, e);
            }
        }
    }

    private void updatePyramidWithTagValue() {
        switch (field.tag) {
            case reader.STACK_TYPE:
                value = reader.getStackType(value);
                break;
            case reader.DEVICE_SUBTYPE:
                value = reader.getDeviceSubtype(value);
                pyramid.deviceTypes.add(value);
                break;
            case reader.DEVICE_ID:
                pyramid.deviceIDs.add(value);
                break;
            case reader.DEVICE_NAME:
                pyramid.deviceNames.add(value);
                break;
            case reader.DEVICE_MANUFACTURER:
                pyramid.deviceManufacturers.add(value);
                break;
            case reader.EXPOSURE_TIME:
                updateExposureTime();
                break;
            case reader.CREATION_TIME:
                if (pyramid.acquisitionTime == null) {
                    pyramid.acquisitionTime = Long.parseLong(value);
                }
                break;
            case reader.REFRACTIVE_INDEX:
                pyramid.refractiveIndex = DataTools.parseDouble(value);
                break;
            case reader.OBJECTIVE_MAG:
                pyramid.magnification = DataTools.parseDouble(value);
                break;
            case reader.NUMERICAL_APERTURE:
                pyramid.numericalAperture = DataTools.parseDouble(value);
                break;
            case reader.WORKING_DISTANCE:
                pyramid.workingDistance = DataTools.parseDouble(value);
                break;
            case reader.OBJECTIVE_NAME:
                pyramid.objectiveNames.add(value);
                break;
            case reader.OBJECTIVE_TYPE:
                pyramid.objectiveTypes.add(Integer.parseInt(value));
                break;
            case reader.BIT_DEPTH:
                pyramid.bitDepth = Integer.parseInt(value);
                break;
            case reader.X_BINNING:
                pyramid.binningX = Integer.parseInt(value);
                break;
            case reader.Y_BINNING:
                pyramid.binningY = Integer.parseInt(value);
                break;
            case reader.CAMERA_GAIN:
                pyramid.gain = DataTools.parseDouble(value);
                break;
            case reader.CAMERA_OFFSET:
                pyramid.offset = DataTools.parseDouble(value);
                break;
            case reader.RED_GAIN:
                pyramid.redGain = DataTools.parseDouble(value);
                break;
            case reader.GREEN_GAIN:
                pyramid.greenGain = DataTools.parseDouble(value);
                break;
            case reader.BLUE_GAIN:
                pyramid.blueGain = DataTools.parseDouble(value);
                break;
            case reader.RED_OFFSET:
                pyramid.redOffset = DataTools.parseDouble(value);
                break;
            case reader.GREEN_OFFSET:
                pyramid.greenOffset = DataTools.parseDouble(value);
                break;
            case reader.BLUE_OFFSET:
                pyramid.blueOffset = DataTools.parseDouble(value);
                break;
            case reader.DEFAULT_BACKGROUND_COLOR:
                pyramid.fillColor = Byte.parseByte(value);
                break;
            case reader.VALUE:
                updateValueTag();
                break;
        }
    }

    private void updateExposureTime() {
        if (tagPrefix.length() == 0) {
            pyramid.exposureTimes.add(Long.parseLong(value));
        } else {
            pyramid.defaultExposureTime = Long.parseLong(value);
            pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
        }
    }

    private void updateValueTag() {
        if (tagPrefix.equals("Channel Wavelength ")) {
            pyramid.channelWavelengths.add(DataTools.parseDouble(value));
        } else if (tagPrefix.startsWith("Objective Working Distance")) {
            pyramid.workingDistance = DataTools.parseDouble(value);
        } else if (tagPrefix.equals("Z start position")) {
            pyramid.zStart = DataTools.parseDouble(value);
        } else if (tagPrefix.equals("Z increment")) {
            pyramid.zIncrement = DataTools.parseDouble(value);
        } else if (tagPrefix.equals("Z value")) {
            pyramid.zValues.add(DataTools.parseDouble(value));
        } else if (tagPrefix.equals("Timestamp ")) {
            pyramid.tValues.add(DataTools.parseDouble(value));
        }
    }

    private void convertTimestampIfNeeded() {
        if (field.tag == reader.DOCUMENT_TIME || field.tag == reader.CREATION_TIME) {
            value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
        }
    }

    private void updateExternalFileFlag() {
        if (field.tag == reader.HAS_EXTERNAL_FILE) {
            reader.expectETS = Integer.parseInt(value) == 1;
        }
    }

    private void storeMetadataIfRequired() {
        if (reader.getTagName(field.tag) != null && populateMetadata) {
            storeMetadataValue();
            updateCounters();
        }
    }

    private void storeMetadataValue() {
        String tagName = reader.getTagName(field.tag);
        if (reader.metadataIndex >= 0) {
            reader.addMetaList(tagPrefix + tagName, value,
                    reader.pyramids.get(reader.metadataIndex).originalMetadata);
        } else if (field.tag != reader.VALUE || tagPrefix.length() > 0) {
            reader.addGlobalMetaList(tagPrefix + tagName, value);
        }
    }

    private void updateCounters() {
        String fullName = tagPrefix + reader.getTagName(field.tag);
        if ("Channel Wavelength Value".equals(fullName)) {
            reader.channelCount++;
        } else if ("Z valueValue".equals(fullName)) {
            reader.zCount++;
        }
    }

    private void updateDimensionOrderingIfActive() {
        if (reader.inDimensionProperties) {
            updateDimensionOrdering();
        }
    }

    private void updateDimensionOrdering() {
        Pyramid p = reader.pyramids.get(reader.metadataIndex);
        if (field.tag == reader.Z_START && !p.dimensionOrdering.containsValue(reader.dimensionTag)) {
            p.dimensionOrdering.put("Z", reader.dimensionTag);
        } else if ((field.tag == reader.TIME_START || field.tag == reader.DIMENSION_VALUE_ID) &&
                !p.dimensionOrdering.containsValue(reader.dimensionTag)) {
            p.dimensionOrdering.put("T", reader.dimensionTag);
        } else if (field.tag == reader.LAMBDA_START &&
                !p.dimensionOrdering.containsValue(reader.dimensionTag)) {
            p.dimensionOrdering.put("L", reader.dimensionTag);
        } else if (field.tag == reader.CHANNEL_PROPERTIES && reader.foundChannelTag &&
                !p.dimensionOrdering.containsValue(reader.dimensionTag)) {
            p.dimensionOrdering.put("C", reader.dimensionTag);
        } else if (field.tag == reader.CHANNEL_PROPERTIES) {
            reader.foundChannelTag = true;
        } else if (field.tag == reader.DIMENSION_MEANING && storedValue != null) {
            updateDimensionMeaning(p);
        }
    }

    private void updateDimensionMeaning(Pyramid p) {
        int dimension = -1;
        try {
            dimension = Integer.parseInt(storedValue);
        } catch (NumberFormatException e) {
            // Ignore parsing error
        }

        switch (dimension) {
            case reader.Z:
                p.dimensionOrdering.put("Z", reader.dimensionTag);
                break;
            case reader.T:
                p.dimensionOrdering.put("T", reader.dimensionTag);
                break;
            case reader.LAMBDA:
                p.dimensionOrdering.put("L", reader.dimensionTag);
                break;
            case reader.C:
                p.dimensionOrdering.put("C", reader.dimensionTag);
                break;
            case reader.PHASE:
                p.dimensionOrdering.put("P", reader.dimensionTag);
                break;
            default:
                // Do nothing for invalid dimensions
        }
    }
}