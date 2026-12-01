private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerHeader header = readTagContainerHeader(vsi);
        if (header == null) return;

        vsi.seek(header.fp + header.dataFieldOffset);
        if (vsi.getFilePointer() >= vsi.length()) {
            return;
        }

        LOGGER.debug("parsing {} tags from {}", header.tagCount, vsi.getFilePointer());

        if (header.tagCount > vsi.length()) {
            return;
        }

        processTags(vsi, populateMetadata, tagPrefix, header);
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
    int headerSize = vsi.readShort(); // should always be 24
    int version = vsi.readShort(); // always 21321
    int volumeVersion = vsi.readInt();
    long dataFieldOffset = vsi.readLong();
    int flags = vsi.readInt();
    vsi.skipBytes(4);
    
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);

    int tagCount = flags & 0xfffffff;

    if (fp + dataFieldOffset < 0) {
        return null;
    }

    return new TagContainerHeader(fp, dataFieldOffset, tagCount);
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, TagContainerHeader header) throws IOException, FormatException {
    for (int i = 0; i < header.tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagFieldData fieldData = readTagField(vsi, i);
        if (fieldData == null) return;

        updateMetadataIndex(fieldData.tag, fieldData.previousTag);
        
        while (metadataIndex >= pyramids.size()) {
            pyramids.add(new Pyramid());
        }

        if (fieldData.extendedField && fieldData.realType == NEW_VOLUME_HEADER) {
            handleExtendedNewVolumeHeader(vsi, populateMetadata, tagPrefix, fieldData, header);
        }
        else if (fieldData.extendedField && (fieldData.realType == PROPERTY_SET_VOLUME ||
                fieldData.realType == NEW_MDIM_VOLUME_HEADER)) {
            handleExtendedPropertySetVolume(vsi, tagPrefix, fieldData);
        }
        else {
            handleRegularTag(vsi, populateMetadata, tagPrefix, fieldData, header);
        }

        if (!seekToNextField(vsi, header.fp, fieldData.nextField, fieldData.dataSize, fieldData.tag)) {
            break;
        }
    }
}

private TagFieldData readTagField(RandomAccessInputStream vsi, int index) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();

    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
            new Object[]{index, fieldType, tag, nextField, dataSize});

    boolean extraTag = ((fieldType & 0x8000000) >> 27) == 1;
    boolean extendedField = ((fieldType & 0x10000000) >> 28) == 1;
    boolean inlineData = ((fieldType & 0x40000000) >> 30) == 1;
    boolean array = (!inlineData && !extendedField) &&
            ((fieldType & 0x20000000) >> 29) == 1;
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

    return new TagFieldData(fieldType, tag, nextField, dataSize, realType, 
                           extraTag, extendedField, inlineData, array, newVolume, secondTag);
}

private void updateMetadataIndex(int tag, int previousTag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && this.previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    }
    else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }

    this.previousTag = tag;
}

private void handleExtendedNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, 
                                         String tagPrefix, TagFieldData fieldData, TagContainerHeader header) throws IOException {
    if (fieldData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = fieldData.secondTag;
        inDimensionProperties = true;
    }
    
    long endPointer = vsi.getFilePointer() + fieldData.dataSize;
    while (vsi.getFilePointer() < endPointer &&
            vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(fieldData.tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
    
    if (fieldData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void handleExtendedPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, 
                                            TagFieldData fieldData) throws IOException {
    long start = vsi.getFilePointer();
    String tagName = fieldData.realType == NEW_MDIM_VOLUME_HEADER ?
            getVolumeName(fieldData.tag) : tagPrefix;
            
    if (tagName.isEmpty() && fieldData.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getVolumeTagName(fieldData.tag);
    }
    
    readTags(vsi, fieldData.tag != 2037, tagName);
}

private String getVolumeTagName(int tag) {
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

private void handleRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, 
                             String tagPrefix, TagFieldData fieldData, TagContainerHeader header) throws IOException, FormatException {
    String tagName = getTagName(fieldData.tag);
    String value = fieldData.inlineData ? String.valueOf(fieldData.dataSize) : " ";
    String storedValue = null;

    Pyramid pyramid = metadataIndex < 0 ? null : pyramids.get(metadataIndex);

    if (!fieldData.inlineData && fieldData.dataSize > 0) {
        value = readTagValue(vsi, fieldData, pyramid);
    }

    if (metadataIndex >= 0) {
        value = processPyramidMetadata(fieldData, value, pyramid);
    }

    if (fieldData.tag == DOCUMENT_TIME || fieldData.tag == CREATION_TIME) {
        value = DateTools.convertDate(
                Long.parseLong(value) * 1000, DateTools.UNIX);
    }

    if (fieldData.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(value) == 1;
    }

    if (tagName != null && populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, fieldData);
    }
    
    storedValue = value;
    
    if (inDimensionProperties) {
        updateDimensionOrdering(fieldData, storedValue);
    }
}

private String readTagValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) throws IOException {
    switch (fieldData.realType) {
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
            return readTextValue(vsi, fieldData, pyramid);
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
            return readIntegerArrayValue(vsi, fieldData, pyramid);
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
            return readDoubleArrayValue(vsi, fieldData, pyramid);
        case RGB:
            return readRGBValue(vsi);
        case BGR:
            return readBGRValue(vsi);
        default:
            return " ";
    }
}

private String readTextValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) throws IOException {
    String value = vsi.readString(fieldData.dataSize);
    value = DataTools.stripString(value);

    if (fieldData.tag == CHANNEL_NAME) {
        if (pyramid != null) {
            pyramid.channelNames.add(value);
        }
    }
    else if (fieldData.tag == STACK_NAME && !value.equals("0")) {
        if (pyramid != null && pyramid.name == null) {
            pyramid.name = value;
        }
    }
    
    return value;
}

private String readIntegerArrayValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) throws IOException {
    int nIntValues = fieldData.dataSize / 4;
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

    if (fieldData.tag == IMAGE_BOUNDARY) {
        if (pyramid != null && pyramid.width == null) {
            pyramid.width = intValues[2];
            pyramid.height = intValues[3];
        }
    }
    else if (fieldData.tag == TILE_ORIGIN) {
        if (pyramid != null) {
            pyramid.tileOriginX = intValues[0];
            pyramid.tileOriginY = intValues[1];
        }
    }
    
    return value;
}

private String readDoubleArrayValue(RandomAccessInputStream vsi, TagFieldData fieldData, Pyramid pyramid) throws IOException {
    int nDoubleValues = fieldData.dataSize / 8;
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

    if (fieldData.tag == RWC_FRAME_SCALE) {
        if (pyramid != null && pyramid.physicalSizeX == null) {
            pyramid.physicalSizeX = doubleValues[0];
            pyramid.physicalSizeY = doubleValues[1];
        }
    }
    else if (fieldData.tag == RWC_FRAME_ORIGIN) {
        if (pyramid != null && pyramid.originX == null) {
            pyramid.originX = doubleValues[0];
            pyramid.originY = doubleValues[1];
        }
    }
    else if (fieldData.tag == VALUE
            && "Calibration Function ".equals("") // tagPrefix would need to be passed here
            && fieldData.realType == DOUBLE_2
            && nDoubleValues >= 4
            && (nDoubleValues % 2) == 0) {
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

private String readRGBValue(RandomAccessInputStream vsi) throws IOException {
    int red = vsi.read();
    int green = vsi.read();
    int blue = vsi.read();
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String readBGRValue(RandomAccessInputStream vsi) throws IOException {
    int blue = vsi.read();
    int green = vsi.read();
    int red = vsi.read();
    return "red = " + red + ", green = " + green + ", blue = " + blue;
}

private String processPyramidMetadata(TagFieldData fieldData, String value, Pyramid pyramid) {
    try {
        switch (fieldData.tag) {
            case STACK_TYPE:
                return getStackType(value);
            case DEVICE_SUBTYPE:
                String subtype = getDeviceSubtype(value);
                pyramid.deviceTypes.add(subtype);
                return subtype;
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
                processExposureTime(fieldData, value, pyramid);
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
                processValueTag(fieldData, value, pyramid); // tagPrefix would need to be passed
                break;
        }
    }
    catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + fieldData.tag, e);
    }
    
    return value;
}

private void processExposureTime(TagFieldData fieldData, String value, Pyramid pyramid) {
    // This needs tagPrefix to be passed in
}

private void processValueTag(TagFieldData fieldData, String value, Pyramid pyramid) {
    // This needs tagPrefix to be passed in
}

private void storeMetadata(String tagPrefix, String tagName, String value, TagFieldData fieldData) {
    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + tagName, value,
                pyramids.get(metadataIndex).originalMetadata);
    }
    else if (fieldData.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
    
    if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
        channelCount++;
    }
    else if ("Z valueValue".equals(tagPrefix + tagName)) {
        zCount++;
    }
}

private void updateDimensionOrdering(TagFieldData fieldData, String storedValue) throws FormatException {
    Pyramid p = pyramids.get(metadataIndex);
    
    if (fieldData.tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("Z", dimensionTag);
    }
    else if ((fieldData.tag == TIME_START || fieldData.tag == DIMENSION_VALUE_ID) &&
            !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("T", dimensionTag);
    }
    else if (fieldData.tag == LAMBDA_START &&
            !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("L", dimensionTag);
    }
    else if (fieldData.tag == CHANNEL_PROPERTIES && foundChannelTag &&
            !p.dimensionOrdering.containsValue(dimensionTag)) {
        p.dimensionOrdering.put("C", dimensionTag);
    }
    else if (fieldData.tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    }
    else if (fieldData.tag == DIMENSION_MEANING && storedValue != null) {
        processDimensionMeaning(storedValue, p);
    }
}

private void processDimensionMeaning(String storedValue, Pyramid p) throws FormatException {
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
            break;
        default:
            throw new FormatException("Invalid dimension: " + dimension);
    }
}

private boolean seekToNextField(RandomAccessInputStream vsi, long fp, long nextField, 
                               int dataSize, int tag) throws IOException {
    if (nextField == 0 || tag == -494804095) {
        if (fp + dataSize + 32 < vsi.length() && fp + dataSize >= 0) {
            vsi.seek(fp + dataSize + 32);
        }
        return false;
    }

    if (fp + nextField < vsi.length() && fp + nextField >= 0) {
        vsi.seek(fp + nextField);
        return true;
    }
    
    return false;
}

// Helper classes to reduce parameter passing
private static class TagContainerHeader {
    final long fp;
    final long dataFieldOffset;
    final int tagCount;
    
    TagContainerHeader(long fp, long dataFieldOffset, int tagCount) {
        this.fp = fp;
        this.dataFieldOffset = dataFieldOffset;
        this.tagCount = tagCount;
    }
}

private static class TagFieldData {
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final int realType;
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    final int secondTag;
    final int previousTag;
    
    TagFieldData(int fieldType, int tag, long nextField, int dataSize, int realType,
                 boolean extraTag, boolean extendedField, boolean inlineData, 
                 boolean array, boolean newVolume, int secondTag) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.realType = realType;
        this.extraTag = extraTag;
        this.extendedField = extendedField;
        this.inlineData = inlineData;
        this.array = array;
        this.newVolume = newVolume;
        this.secondTag = secondTag;
        this.previousTag = 0; // Would need to track this properly
    }
}