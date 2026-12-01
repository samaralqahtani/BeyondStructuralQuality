protected String getKey(int tagID) {
    if (tagID == 1537 && context == Context.SCALING) {
        return "Scale Unit for Z"; // Special case for context
    }
    return TagConstants.TAG_MAP.getOrDefault(tagID, "tag_ID_" + tagID);
}

// New helper class for tag constants
private static class TagConstants {
    private static final Map<Integer, String> TAG_MAP = initializeTagMap();

    private static Map<Integer, String> initializeTagMap() {
        Map<Integer, String> tagMap = new HashMap<>();
        // Add tag mappings
        addTags(tagMap, new int[]{-1}, "INVALID");
        addTags(tagMap, new int[]{222}, "Compression");
        addTags(tagMap, new int[]{257}, "DateMappingTable");
        addTags(tagMap, new int[]{258}, "BlackValue");
        addTags(tagMap, new int[]{259}, "WhiteValue");
        addTags(tagMap, new int[]{260}, "ImageDataMappingAutoRange");
        addTags(tagMap, new int[]{261}, "Thumbnail");
        addTags(tagMap, new int[]{262}, "GammaValue");
        addTags(tagMap, new int[]{264}, "ImageOverExposure");
        addTags(tagMap, new int[]{265, 266, 267, 268}, "ImageRelativeTime");
        addTags(tagMap, new int[]{300}, "ImageRelativeTime");
        addTags(tagMap, new int[]{301, 302, 303, 305}, "ImageBaseTime");
        addTags(tagMap, new int[]{333}, "RelFocusPosition1");
        addTags(tagMap, new int[]{334}, "RelFocusPosition2");
        addTags(tagMap, new int[]{513}, "ObjectType");
        addTags(tagMap, new int[]{515}, "ImageWidth");
        addTags(tagMap, new int[]{516}, "ImageHeight");
        addTags(tagMap, new int[]{517}, "Number Raw Count");
        addTags(tagMap, new int[]{518}, "PixelType");
        addTags(tagMap, new int[]{519}, "NumberOfRawImages");
        addTags(tagMap, new int[]{520}, "ImageSize");
        addTags(tagMap, new int[]{521}, "CompressionFactorForSave");
        addTags(tagMap, new int[]{522}, "DocumentSaveFlags");
        addTags(tagMap, new int[]{523}, "Acquisition pause annotation");
        addTags(tagMap, new int[]{530}, "Document Subtype");
        addTags(tagMap, new int[]{531}, "Acquisition Bit Depth");
        addTags(tagMap, new int[]{532}, "Image Memory Usage (RAM)");
        addTags(tagMap, new int[]{534}, "Z-Stack single representative");
        addTags(tagMap, new int[]{769}, "Scale Factor for X");
        addTags(tagMap, new int[]{770}, "Scale Unit for X");
        addTags(tagMap, new int[]{771}, "Scale Width");
        addTags(tagMap, new int[]{772}, "Scale Factor for Y");
        addTags(tagMap, new int[]{773}, "Scale Unit for Y");
        addTags(tagMap, new int[]{774}, "Scale Height");
        addTags(tagMap, new int[]{775}, "Scale Factor for Z");
        addTags(tagMap, new int[]{776}, "Scale Unit for Z");
        addTags(tagMap, new int[]{777}, "Scale Depth");
        addTags(tagMap, new int[]{778}, "Scaling Parent");
        addTags(tagMap, new int[]{1001}, "Date");
        addTags(tagMap, new int[]{1002}, "Code");
        addTags(tagMap, new int[]{1003}, "Source");
        addTags(tagMap, new int[]{1004}, "Message");
        addTags(tagMap, new int[]{1025}, "Camera Acquisition Time");
        addTags(tagMap, new int[]{1026}, "8-bit Acquisition");
        addTags(tagMap, new int[]{1027}, "Camera Bit Depth");
        addTags(tagMap, new int[]{1029}, "MonoReferenceLow");
        addTags(tagMap, new int[]{1030}, "MonoReferenceHigh");
        addTags(tagMap, new int[]{1031}, "RedReferenceLow");
        addTags(tagMap, new int[]{1032}, "RedReferenceHigh");
        addTags(tagMap, new int[]{1033}, "GreenReferenceLow");
        addTags(tagMap, new int[]{1034}, "GreenReferenceHigh");
        addTags(tagMap, new int[]{1035}, "BlueReferenceLow");
        addTags(tagMap, new int[]{1036}, "BlueReferenceHigh");
        addTags(tagMap, new int[]{1041}, "FrameGrabber Name");
        addTags(tagMap, new int[]{1042}, "Camera");
        addTags(tagMap, new int[]{1044}, "CameraTriggerSignalType");
        addTags(tagMap, new int[]{1045}, "CameraTriggerEnable");
        addTags(tagMap, new int[]{1046}, "GrabberTimeout");
        addTags(tagMap, new int[]{1047}, "Camera Acquisition Time");
        addTags(tagMap, new int[]{1281}, "MultiChannelEnabled");
        addTags(tagMap, new int[]{1282}, "MultiChannel Color");
        addTags(tagMap, new int[]{1283}, "MultiChannel Weight");
        addTags(tagMap, new int[]{1284}, "Channel Name");
        addTags(tagMap, new int[]{1536}, "DocumentInformationGroup");
        addTags(tagMap, new int[]{1537}, "Title");
        addTags(tagMap, new int[]{1538}, "Author");
        addTags(tagMap, new int[]{1539}, "Keywords");
        addTags(tagMap, new int[]{1540}, "Comments");
        addTags(tagMap, new int[]{1541}, "SampleID");
        addTags(tagMap, new int[]{1542}, "Subject");
        addTags(tagMap, new int[]{1543}, "RevisionNumber");
        addTags(tagMap, new int[]{1544}, "Save Folder");
        addTags(tagMap, new int[]{1545}, "FileLink");
        addTags(tagMap, new int[]{1546}, "Document Type");
        addTags(tagMap, new int[]{1547}, "Storage Media");
        addTags(tagMap, new int[]{1548}, "File ID");
        addTags(tagMap, new int[]{1549}, "Reference");
        addTags(tagMap, new int[]{1550}, "File Date");
        addTags(tagMap, new int[]{1551}, "File Size");
        addTags(tagMap, new int[]{1553}, "Filename");
        addTags(tagMap, new int[]{1792}, "ProjectGroup");
        addTags(tagMap, new int[]{1793}, "Acquisition Date");
        addTags(tagMap, new int[]{1794}, "Last modified by");
        addTags(tagMap, new int[]{1795}, "User Company");
        addTags(tagMap, new int[]{1796}, "User Company Logo");
        addTags(tagMap, new int[]{1797}, "Image");
        addTags(tagMap, new int[]{1800}, "User ID");
        addTags(tagMap, new int[]{1801}, "User Name");
        addTags(tagMap, new int[]{1802}, "User City");
        addTags(tagMap, new int[]{1803}, "User Address");
        addTags(tagMap, new int[]{1804}, "User Country");
        addTags(tagMap, new int[]{1805}, "User Phone");
        addTags(tagMap, new int[]{1806}, "User Fax");
        // Add remaining mappings here...
        return tagMap;
    }

    private static void addTags(Map<Integer, String> map, int[] keys, String value) {
        for (int key : keys) {
            map.put(key, value);
        }
    }
}