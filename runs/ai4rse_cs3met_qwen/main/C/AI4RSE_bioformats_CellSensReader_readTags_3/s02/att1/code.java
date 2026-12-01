private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (shouldSkipTagProcessing(header, tagCount)) return;

        vsi.seek(header.fp + header.dataFieldOffset);
        processTags(vsi, populateMetadata, tagPrefix, tagCount);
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
    
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);
    
    return new TagContainerHeader(fp, headerSize, version, volumeVersion, dataFieldOffset, flags);
}

private boolean shouldSkipTagProcessing(TagContainerHeader header, int tagCount) {
    return header.fp + header.dataFieldOffset < 0 || 
           header.fp + header.dataFieldOffset >= vsi.length() || 
           tagCount > vsi.length();
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, int tagCount) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagField field = readTagField(vsi, i);
        if (field == null) return;

        updateMetadataIndex(field.tag);
        
        while (metadataIndex >= pyramids.size()) {
            pyramids.add(new Pyramid());
        }

        if (field.extendedField && field.realType == NEW_VOLUME_HEADER) {
            processExtendedVolumeHeader(vsi, populateMetadata, tagPrefix, field);
        }
        else if (field.extendedField && (field.realType == PROPERTY_SET_VOLUME || field.realType == NEW_MDIM_VOLUME_HEADER)) {
            processPropertySetVolume(vsi, tagPrefix, field);
        }
        else {
            processRegularTag(vsi, populateMetadata, tagPrefix, field);
        }

        if (shouldExitProcessing(field.nextField, vsi.getFilePointer())) {
            return;
        }

        if (field.fp + field.nextField < vsi.length() && field.fp + field.nextField >= 0) {
            vsi.seek(field.fp + field.nextField);
        } else {
            break;
        }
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
    
    LOGGER.debug("  inlineData = {}", inlineData);
    LOGGER.debug("  extraTag = {}", extraTag);
    LOGGER.debug("  extendedField = {}", extendedField);
    LOGGER.debug("  realType = {}", realType);

    if (tag < 0) {
        if (!inlineData && dataSize + vsi.getFilePointer() < vsi.length()) {
            vsi.skipBytes(dataSize);
        }
        return null;
    }

    return new TagField(fp, fieldType, tag, nextField, dataSize, realType, secondTag, 
                       extraTag, extendedField, inlineData, array, newVolume);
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

private void processExtendedVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, TagField field) throws IOException {
    if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = field.secondTag;
        inDimensionProperties = true;
    }
    
    long endPointer = vsi.getFilePointer() + field.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(field.tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
    
    if (field.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, TagField field) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = field.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(field.tag) : tagPrefix;
    
    if (tagName.isEmpty() && field.realType == NEW_MDIM_VOLUME_HEADER) {
        switch (field.tag) {
            case Z_START:
                tagName = "Z start position";
                break;
            case Z_INCREMENT:
                tagName = "Z increment";
                break;
            case Z_VALUE:
                tagName = "Z value";
                break;
        }
    }
    
    readTags(vsi, field.tag != 2037, tagName);
}

private void processRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, TagField field) throws IOException {
    String tagName = getTagName(field.tag);
    String value = field.inlineData ? String.valueOf(field.dataSize) : " ";
    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);
    String storedValue = null;

    if (!field.inlineData && field.dataSize > 0) {
        value = readTagValue(vsi, field, pyramid);
    }

    if (metadataIndex >= 0) {
        updatePyramidMetadata(field, value, pyramid);
    }

    if (field.tag == DOCUMENT_TIME || field.tag == CREATION_TIME) {
        value = DateTools.convertDate(Long.parseLong(value) * 1000, DateTools.UNIX);
    }

    if (field.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }

    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, field);
    }
    
    storedValue = value;
    processDimensionProperties(field, storedValue);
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
            int intValue = vsi.readInt();
            return String.valueOf(intValue);
        case LONG:
        case ULONG:
        case TIMESTAMP:
            long longValue = vsi.readLong();
            return String.valueOf(longValue);
        case FLOAT:
            return String.valueOf(vsi.readFloat());
        case DOUBLE:
        case DATE:
            return String.valueOf(vsi.readDouble());
        case BOOLEAN:
            return Boolean.valueOf(vsi.readBoolean()).toString();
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

    if (field.tag == CHANNEL_NAME) {
        if (pyramid != null) {
            pyramid.channelNames.add(value);
        }
    }
    else if (field.tag == STACK_NAME && !value.equals("0")) {
        if (pyramid != null && pyramid.name == null) {
            pyramid.name = value;
        }
    }
    
    return value;
}

private String readIntegerArrayTagValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
    int nIntValues = field.dataSize / 4;
    int[] intValues = new int[nIntValues];
    StringBuilder sb = new StringBuilder();
    
    if (nIntValues > 1) {
        sb.append("(");
    }
    
    for (int v = 0; v < nIntValues; v++) {
        intValues[v] = vsi.readInt();
        sb.append(intValues[v]);
        if (v < nIntValues - 1) {
            sb.append(", ");
        }
    }
    
    if (nIntValues > 1) {
        sb.append(")");
    }
    
    String value = sb.toString();
    
    if (field.tag == IMAGE_BOUNDARY) {
        if (pyramid != null && pyramid.width == null) {
            pyramid.width = intValues[2];
            pyramid.height = intValues[3];
        }
    }
    else if (field.tag == TILE_ORIGIN) {
        if (pyramid != null) {
            pyramid.tileOriginX = intValues[0];
            pyramid.tileOriginY = intValues[1];
        }
    }
    
    return value;
}

private String readDoubleArrayTagValue(RandomAccessInputStream vsi, TagField field, Pyramid pyramid) throws IOException {
    int nDoubleValues = field.dataSize / 8;
    double[] doubleValues = new double[nDoubleValues];
    StringBuilder sb = new StringBuilder();
    
    if (nDoubleValues > 1) {
        sb.append("(");
    }
    
    for (int v = 0; v < nDoubleValues; v++) {
        doubleValues[v] = vsi.readDouble();
        sb.append(doubleValues[v]);
        if (v < nDoubleValues - 1) {
            sb.append(", ");
        }
    }
    
    if (nDoubleValues > 1) {
        sb.append(')');
    }
    
    String value = sb.toString();
    
    if (field.tag == RWC_FRAME_SCALE) {
        if (pyramid != null && pyramid.physicalSizeX == null) {
            pyramid.physicalSizeX = doubleValues[0];
            pyramid.physicalSizeY = doubleValues[1];
        }
    }
    else if (field.tag == RWC_FRAME_ORIGIN) {
        if (pyramid != null && pyramid.originX == null) {
            pyramid.originX = doubleValues[0];
            pyramid.originY = doubleValues[1];
        }
    }
    else if (field.tag == VALUE && "Calibration Function ".equals(tagPrefix) && 
             field.realType == DOUBLE_2 && nDoubleValues >= 4 && (nDoubleValues % 2) == 0) {
        processCalibrationFunction(doubleValues, nDoubleValues);
    }
    
    return value;
}

private void processCalibrationFunction(double[] doubleValues, int nDoubleValues) {
    int nPairs = nDoubleValues / 2;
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
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String readBGRTagValue(RandomAccessInputStream vsi) throws IOException {
    int blue = vsi.read();
    int green = vsi.read();
    int red = vsi.read();
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private void updatePyramidMetadata(TagField field, String value, Pyramid pyramid) {
    try {
        switch (field.tag) {
            case STACK_TYPE:
                value = getStackType(value);
                break;
            case DEVICE_SUBTYPE:
                value = getDeviceSubtype(value);
                pyramid.deviceTypes.add(value);
                break;
            case DEVICE_ID:
                pyramid.deviceIDs.add(value);
                break;
            case DEVICE_NAME:
                pyramid.deviceNames.add(value);
                break;
            case DEVICE_MANUFACTURER:
                pyramid.deviceManufacturers.add(value);
                break;
            case EXPOSURE_TIME:
                handleExposureTime(field, value, pyramid);
                break;
            case CREATION_TIME:
                if (pyramid.acquisitionTime == null) {
                    pyramid.acquisitionTime = Long.parseLong(value);
                }
                break;
            case REFRACTIVE_INDEX:
                pyramid.refractiveIndex = DataTools.parseDouble(value);
                break;
            case OBJECTIVE_MAG:
                pyramid.magnification = DataTools.parseDouble(value);
                break;
            case NUMERICAL_APERTURE:
                pyramid.numericalAperture = DataTools.parseDouble(value);
                break;
            case WORKING_DISTANCE:
                pyramid.workingDistance = DataTools.parseDouble(value);
                break;
            case OBJECTIVE_NAME:
                pyramid.objectiveNames.add(value);
                break;
            case OBJECTIVE_TYPE:
                pyramid.objectiveTypes.add(Integer.parseInt(value));
                break;
            case BIT_DEPTH:
                pyramid.bitDepth = Integer.parseInt(value);
                break;
            case X_BINNING:
                pyramid.binningX = Integer.parseInt(value);
                break;
            case Y_BINNING:
                pyramid.binningY = Integer.parseInt(value);
                break;
            case CAMERA_GAIN:
                pyramid.gain = DataTools.parseDouble(value);
                break;
            case CAMERA_OFFSET:
                pyramid.offset = DataTools.parseDouble(value);
                break;
            case RED_GAIN:
                pyramid.redGain = DataTools.parseDouble(value);
                break;
            case GREEN_GAIN:
                pyramid.greenGain = DataTools.parseDouble(value);
                break;
            case BLUE_GAIN:
                pyramid.blueGain = DataTools.parseDouble(value);
                break;
            case RED_OFFSET:
                pyramid.redOffset = DataTools.parseDouble(value);
                break;
            case GREEN_OFFSET:
                pyramid.greenOffset = DataTools.parseDouble(value);
                break;
            case BLUE_OFFSET:
                pyramid.blueOffset = DataTools.parseDouble(value);
                break;
            case DEFAULT_BACKGROUND_COLOR:
                pyramid.fillColor = Byte.parseByte(value);
                break;
            case VALUE:
                handleValueTag(field, value, pyramid);
                break;
        }
    }
    catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + field.tag, e);
    }
}

private void handleExposureTime(TagField field, String value, Pyramid pyramid) {
    if (tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(Long.parseLong(value));
    } else {
        pyramid.defaultExposureTime = Long.parseLong(value);
        pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
    }
}

private void handleValueTag(TagField field, String value, Pyramid pyramid) {
    if (tagPrefix.equals("Channel Wavelength ")) {
        pyramid.channelWavelengths.add(DataTools.parseDouble(value));
    }
    else if (tagPrefix.startsWith("Objective Working Distance")) {
        pyramid.workingDistance = DataTools.parseDouble(value);
    }
    else if (tagPrefix.equals("Z start position")) {
        pyramid.zStart = DataTools.parseDouble(value);
    }
    else if (tagPrefix.equals("Z increment")) {
        pyramid.zIncrement = DataTools.parseDouble(value);
    }
    else if (tagPrefix.equals("Z value")) {
        pyramid.zValues.add(DataTools.parseDouble(value));
    }
    else if (tagPrefix.equals("Timestamp ")) {
        pyramid.tValues.add(DataTools.parseDouble(value));
    }
}

private void storeMetadata(String tagPrefix, String tagName, String value, TagField field) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value, pyramids.get(metadataIndex).originalMetadata);
    }
    else if (field.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
    
    if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
        channelCount++;
    }
    else if ("Z valueValue".equals(tagPrefix + tagName)) {
        zCount++;
    }
}

private void processDimensionProperties(TagField field, String storedValue) {
    if (!inDimensionProperties) return;
    
    Pyramid p = pyramids.get(metadataIndex);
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
    int dimension = -1;
    try {
        dimension = Integer.parseInt(storedValue);
    }
    catch (NumberFormatException e) { }
    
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
        default:
            throw new RuntimeException("Invalid dimension: " + dimension);
    }
}

private boolean shouldExitProcessing(long nextField, long filePointer) {
    return nextField == 0 || tag == -494804095;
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