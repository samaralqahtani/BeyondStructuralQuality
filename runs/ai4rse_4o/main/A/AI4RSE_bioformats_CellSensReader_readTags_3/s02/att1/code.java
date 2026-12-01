private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        if (!isValidHeader(vsi)) return;

        TagHeader header = readHeader(vsi);
        if (!isValidDataFieldOffset(vsi, header.dataFieldOffset)) return;

        vsi.seek(header.dataFieldOffset);
        if (!isValidFilePointer(vsi)) return;

        LOGGER.debug("parsing {} tags from {}", header.tagCount, vsi.getFilePointer());
        if (header.tagCount > vsi.length()) return;

        processTags(vsi, header.tagCount, populateMetadata, tagPrefix);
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

private TagHeader readHeader(RandomAccessInputStream vsi) throws IOException {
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

    int tagCount = flags & 0xfffffff;
    return new TagHeader(headerSize, version, volumeVersion, dataFieldOffset, tagCount);
}

private boolean isValidDataFieldOffset(RandomAccessInputStream vsi, long dataFieldOffset) throws IOException {
    long fp = vsi.getFilePointer();
    return fp + dataFieldOffset >= 0;
}

private boolean isValidFilePointer(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() < vsi.length();
}

private void processTags(RandomAccessInputStream vsi, int tagCount, boolean populateMetadata, String tagPrefix) throws IOException {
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
    return new TagData(fieldType, tag, nextField, dataSize);
}

private boolean processTag(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.tag < 0) {
        skipInvalidTag(vsi, tagData);
        return false;
    }

    if (isExtendedField(tagData)) {
        processExtendedField(vsi, tagData, populateMetadata, tagPrefix);
    } else {
        processStandardField(vsi, tagData, populateMetadata, tagPrefix);
    }

    return moveToNextField(vsi, tagData);
}

private void skipInvalidTag(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (!isInlineData(tagData) && tagData.dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(tagData.dataSize);
    }
}

private boolean isExtendedField(TagData tagData) {
    return (tagData.fieldType & 0x10000000) >> 28 == 1;
}

private boolean isInlineData(TagData tagData) {
    return (tagData.fieldType & 0x40000000) >> 30 == 1;
}

private void processExtendedField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.realType == NEW_VOLUME_HEADER) {
        processNewVolumeHeader(vsi, tagData, populateMetadata, tagPrefix);
    } else if (tagData.realType == PROPERTY_SET_VOLUME || tagData.realType == NEW_MDIM_VOLUME_HEADER) {
        processPropertySetVolume(vsi, tagData, tagPrefix);
    }
}

private void processNewVolumeHeader(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    long endPointer = vsi.getFilePointer() + tagData.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata, getVolumeName(tagData.tag));
        if (start >= vsi.getFilePointer()) break;
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, TagData tagData, String tagPrefix) throws IOException {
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

private void processStandardField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    String tagName = getTagName(tagData.tag);
    String value = isInlineData(tagData) ? String.valueOf(tagData.dataSize) : readFieldValue(vsi, tagData);

    if (populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, tagData);
    }
}

private String readFieldValue(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    // Simplified field value reading logic. Add specific cases as needed.
    switch (tagData.realType) {
        case CHAR:
        case UCHAR:
            return String.valueOf(vsi.read());
        case SHORT:
        case USHORT:
            return String.valueOf(vsi.readShort());
        case INT:
        case UINT:
            return String.valueOf(vsi.readInt());
        case LONG:
        case ULONG:
            return String.valueOf(vsi.readLong());
        case FLOAT:
            return String.valueOf(vsi.readFloat());
        case DOUBLE:
            return String.valueOf(vsi.readDouble());
        default:
            return "";
    }
}

private void storeMetadata(String tagPrefix, String tagName, String value, TagData tagData) {
    if (tagName != null) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private boolean moveToNextField(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (tagData.nextField == 0) return false;

    long nextFieldPointer = vsi.getFilePointer() + tagData.nextField;
    if (nextFieldPointer < vsi.length() && nextFieldPointer >= 0) {
        vsi.seek(nextFieldPointer);
        return true;
    }
    return false;
}

// Helper classes for better encapsulation
private static class TagHeader {
    int headerSize, version, volumeVersion, tagCount;
    long dataFieldOffset;

    TagHeader(int headerSize, int version, int volumeVersion, long dataFieldOffset, int tagCount) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.tagCount = tagCount;
    }
}

private static class TagData {
    int fieldType, tag, dataSize, realType;
    long nextField;

    TagData(int fieldType, int tag, long nextField, int dataSize) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.realType = fieldType & 0xffffff;
    }

    @Override
    public String toString() {
        return String.format("fieldType=%d, tag=%d, nextField=%d, dataSize=%d", fieldType, tag, nextField, dataSize);
    }
}