private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        if (!isValidHeader(vsi)) return;

        long dataFieldOffset = readHeader(vsi);
        if (!isValidDataFieldOffset(vsi, dataFieldOffset)) return;

        int tagCount = readTagCount(vsi);
        if (!isValidTagCount(vsi, tagCount)) return;

        parseTags(vsi, tagCount, populateMetadata, tagPrefix);
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private boolean isValidHeader(RandomAccessInputStream vsi) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + 24 >= vsi.length()) return false;
    LOGGER.debug("reading tag container data from {}", fp);
    return true;
}

private long readHeader(RandomAccessInputStream vsi) throws IOException {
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

    return dataFieldOffset;
}

private boolean isValidDataFieldOffset(RandomAccessInputStream vsi, long dataFieldOffset) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + dataFieldOffset < 0) return false;

    vsi.seek(fp + dataFieldOffset);
    if (vsi.getFilePointer() >= vsi.length()) return false;

    return true;
}

private int readTagCount(RandomAccessInputStream vsi) throws IOException {
    int flags = vsi.readInt();
    return flags & 0xfffffff;
}

private boolean isValidTagCount(RandomAccessInputStream vsi, int tagCount) throws IOException {
    if (tagCount > vsi.length()) return false;
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());
    return true;
}

private void parseTags(RandomAccessInputStream vsi, int tagCount, boolean populateMetadata, String tagPrefix) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (!isValidTag(vsi)) break;

        TagData tagData = readTagData(vsi);
        LOGGER.debug("  tag #{}: {}", i, tagData);

        if (!processTag(vsi, tagData, populateMetadata, tagPrefix)) break;
    }
}

private boolean isValidTag(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 < vsi.length();
}

private TagData readTagData(RandomAccessInputStream vsi) throws IOException {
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
    int secondTag = extraTag ? vsi.readInt() : -1;

    return new TagData(fieldType, tag, nextField, dataSize, extraTag, extendedField, inlineData, array, newVolume, realType, secondTag);
}

private boolean processTag(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.tag < 0) {
        skipInvalidTag(vsi, tagData);
        return false;
    }

    updateMetadataIndex(tagData);

    if (tagData.extendedField) {
        handleExtendedField(vsi, tagData, populateMetadata, tagPrefix);
    } else {
        handleStandardField(vsi, tagData, populateMetadata, tagPrefix);
    }

    return moveToNextField(vsi, tagData);
}

private void skipInvalidTag(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (!tagData.inlineData && tagData.dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(tagData.dataSize);
    }
}

private void updateMetadataIndex(TagData tagData) {
    if (tagData.tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    } else if (tagData.tag == DOCUMENT_PROPERTIES || tagData.tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tagData.tag;
}

private void handleExtendedField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.realType == NEW_VOLUME_HEADER) {
        handleNewVolumeHeader(vsi, tagData, populateMetadata);
    } else if (tagData.realType == PROPERTY_SET_VOLUME || tagData.realType == NEW_MDIM_VOLUME_HEADER) {
        handlePropertySetVolume(vsi, tagData, tagPrefix);
    }
}

private void handleNewVolumeHeader(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata) throws IOException {
    if (tagData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = tagData.secondTag;
        inDimensionProperties = true;
    }

    long endPointer = vsi.getFilePointer() + tagData.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tagData.tag));
        long end = vsi.getFilePointer();
        if (start >= end) break;
    }

    if (tagData.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void handlePropertySetVolume(RandomAccessInputStream vsi, TagData tagData, String tagPrefix) throws IOException {
    String tagName = tagData.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(tagData.tag) : tagPrefix;
    if (tagName.isEmpty() && tagData.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getSpecialTagName(tagData.tag);
    }
    readTags(vsi, tagData.tag != 2037, tagName);
}

private String getSpecialTagName(int tag) {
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

private void handleStandardField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    String tagName = getTagName(tagData.tag);
    String value = tagData.inlineData ? String.valueOf(tagData.dataSize) : " ";

    if (!tagData.inlineData && tagData.dataSize > 0) {
        value = readFieldValue(vsi, tagData);
    }

    if (metadataIndex >= 0) {
        updatePyramidMetadata(tagData, value);
    }

    if (populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, tagData);
    }
}

private String readFieldValue(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    switch (tagData.realType) {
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
            return Boolean.toString(vsi.readBoolean());
        case TCHAR:
        case UNICODE_TCHAR:
            return DataTools.stripString(vsi.readString(tagData.dataSize));
        default:
            return readComplexFieldValue(vsi, tagData);
    }
}

private String readComplexFieldValue(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    // Handle complex field types (arrays, RGB, etc.)
    // Implementation omitted for brevity
    return "";
}

private void updatePyramidMetadata(TagData tagData, String value) {
    // Update pyramid metadata based on tag and value
    // Implementation omitted for brevity
}

private void storeMetadata(String tagPrefix, String tagName, String value, TagData tagData) {
    // Store metadata in global or pyramid-specific lists
    // Implementation omitted for brevity
}

private boolean moveToNextField(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (tagData.nextField == 0 || tagData.tag == -494804095) {
        long fp = vsi.getFilePointer();
        if (fp + tagData.dataSize + 32 < vsi.length() && fp + tagData.dataSize >= 0) {
            vsi.seek(fp + tagData.dataSize + 32);
        }
        return false;
    }

    long fp = vsi.getFilePointer();
    if (fp + tagData.nextField < vsi.length() && fp + tagData.nextField >= 0) {
        vsi.seek(fp + tagData.nextField);
    } else {
        return false;
    }

    return true;
}

private static class TagData {
    int fieldType, tag, dataSize, realType, secondTag;
    long nextField;
    boolean extraTag, extendedField, inlineData, array, newVolume;

    TagData(int fieldType, int tag, long nextField, int dataSize, boolean extraTag, boolean extendedField,
            boolean inlineData, boolean array, boolean newVolume, int realType, int secondTag) {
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
    }

    @Override
    public String toString() {
        return String.format("fieldType=%d, tag=%d, nextField=%d, dataSize=%d, extraTag=%b, extendedField=%b, inlineData=%b, array=%b, newVolume=%b, realType=%d, secondTag=%d",
                fieldType, tag, nextField, dataSize, extraTag, extendedField, inlineData, array, newVolume, realType, secondTag);
    }
}