private String getTagName(int tag) {
    // Group tags by category for better organization
    String tagName = getSlideTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getCameraTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDocumentTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDimensionTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDisplayTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getObjectiveTagName(tag);
    if (tagName != null) return tagName;
    
    tagName = getDeviceTagName(tag);
    if (tagName != null) return tagName;
    
    // Handle remaining tags
    return getOtherTagName(tag);
}

private String getSlideTagName(int tag) {
    return switch (tag) {
        case SLIDE_SPECIMEN -> "Specimen";
        case SLIDE_TISSUE -> "Tissue";
        case SLIDE_PREPARATION -> "Preparation";
        case SLIDE_STAINING -> "Staining";
        case SLIDE_INFO -> "Slide Info";
        case SLIDE_NAME -> "Slide Name";
        case 120635 -> "Slide Bar Code";
        case 120638 -> "Tray No.";
        case 120637 -> "Slide No.";
        default -> null;
    };
}

private String getCameraTagName(int tag) {
    return switch (tag) {
        case EXPOSURE_TIME -> "Exposure time (microseconds)";
        case CAMERA_GAIN -> "Camera gain";
        case CAMERA_OFFSET -> "Camera offset";
        case CAMERA_GAMMA -> "Gamma";
        case SHARPNESS -> "Sharpness";
        case RED_GAIN -> "Red channel gain";
        case GREEN_GAIN -> "Green channel gain";
        case BLUE_GAIN -> "Blue channel gain";
        case RED_OFFSET -> "Red channel offset";
        case GREEN_OFFSET -> "Green channel offset";
        case BLUE_OFFSET -> "Blue channel offset";
        case SHADING_SUB -> "Shading sub";
        case SHADING_MUL -> "Shading mul";
        case X_BINNING -> "Binning (X)";
        case Y_BINNING -> "Binning (Y)";
        case CLIPPING -> "Clipping";
        case MIRROR_H -> "Mirror (horizontal)";
        case MIRROR_V -> "Mirror (vertical)";
        case CLIPPING_STATE -> "Clipping state";
        case ICC_ENABLED -> "ICC enabled";
        case BRIGHTNESS -> "Brightness";
        case CONTRAST -> "Contrast";
        case CONTRAST_TARGET -> "Contrast reference";
        case ACCUMULATION -> "Camera accumulation";
        case AVERAGING -> "Camera averaging";
        case ISO_SENSITIVITY -> "ISO sensitivity";
        case ACCUMULATION_MODE -> "Camera accumulation mode";
        case AUTOEXPOSURE -> "Autoexposure enabled";
        case EXPOSURE_METERING_MODE -> "Autoexposure metering mode";
        case BIT_DEPTH -> "Camera Actual Bit Depth";
        case FRAME_SIZE -> "Camera Maximum Frame Size";
        case HDRI_ON -> "Camera HDRI Enabled";
        case HDRI_FRAMES -> "Camera Images per HDRI image";
        case HDRI_EXPOSURE_RANGE -> "Camera HDRI Exposure Ratio";
        case HDRI_MAP_MODE -> "Camera HDRI Mapping Mode";
        case CUSTOM_GRAYSCALE -> "Camera Custom Grayscale Value";
        case SATURATION -> "Camera Saturation";
        case WB_PRESET_ID -> "Camera White Balance Preset ID";
        case WB_PRESET_NAME -> "Camera White Balance Preset Name";
        case WB_MODE -> "Camera White Balance Mode";
        case CCD_SENSITIVITY -> "Camera CCD Sensitivity";
        case ENHANCED_DYNAMIC_RANGE -> "Camera Enhanced Dynamic Range";
        case PIXEL_CLOCK -> "Camera Pixel Clock (MHz)";
        case COLORSPACE -> "Camera Colorspace";
        case COOLING_ON -> "Camera Cooling Enabled";
        case FAN_SPEED -> "Camera Cooling Fan Speed";
        case TEMPERATURE_TARGET -> "Camera Cooling Temperature Target";
        case GAIN_UNIT -> "Camera Gain Unit";
        case EM_GAIN -> "Camera EM Gain";
        case PHOTON_IMAGING_MODE -> "Camera Photon Imaging Mode";
        case FRAME_TRANSFER -> "Camera Frame Transfer Enabled";
        case ANDOR_SHIFT_SPEED -> "Camera iXon Shift Speed";
        case VCLOCK_AMPLITUDE -> "Camera Vertical Clock Amplitude";
        case SPURIOUS_NOISE_REMOVAL -> "Camera Spurious Noise Removal Enabled";
        case SIGNAL_OUTPUT -> "Camera Signal Output";
        case BASELINE_OFFSET_CLAMP -> "Camera Baseline Offset Clamp";
        case DP80_FRAME_CENTERING -> "Camera DP80 Frame Centering";
        case HOT_PIXEL_CORRECTION -> "Camera Hot Pixel Correction Enabled";
        case NOISE_REDUCTION -> "Camera Noise Reduction";
        case WIDER -> "Camera WiDER";
        case PHOTOBLEACHING -> "Camera Photobleaching Enabled";
        case PREAMP_GAIN_VALUE -> "Camera Preamp Gain";
        case WIDER_ENABLED -> "Camera WiDER Enabled";
        default -> null;
    };
}

private String getDocumentTagName(int tag) {
    return switch (tag) {
        case DOCUMENT_NAME -> "Document Name";
        case DOCUMENT_NOTE -> "Document Note";
        case DOCUMENT_TIME -> "Document Creation Time";
        case DOCUMENT_AUTHOR -> "Document Author";
        case DOCUMENT_COMPANY -> "Document Company";
        case DOCUMENT_CREATOR_NAME -> "Document creator name";
        case DOCUMENT_CREATOR_MAJOR_VERSION -> "Document creator major version";
        case DOCUMENT_CREATOR_MINOR_VERSION -> "Document creator minor version";
        case DOCUMENT_CREATOR_SUB_VERSION -> "Document creator sub version";
        case DOCUMENT_CREATOR_BUILD_NUMBER -> "Product Build Number";
        case DOCUMENT_CREATOR_PACKAGE -> "Document creator package";
        case DOCUMENT_PRODUCT -> "Document product";
        case DOCUMENT_PRODUCT_NAME -> "Document product name";
        case DOCUMENT_PRODUCT_VERSION -> "Document product version";
        case DOCUMENT_TYPE_HINT -> "Document type hint";
        case DOCUMENT_THUMB -> "Document thumbnail";
        default -> null;
    };
}

private String getDimensionTagName(int tag) {
    return switch (tag) {
        case Y_PLANE_DIMENSION_UNIT -> "Image plane rectangle unit (Y dimension)";
        case Y_DIMENSION_UNIT -> "Y dimension unit";
        case Z_START -> "Z stack start";
        case Z_INCREMENT -> "Z stack increment";
        case Z_VALUE -> "Z position";
        case TIME_START -> "Timelapse start";
        case TIME_INCREMENT -> "Timelapse increment";
        case TIME_VALUE -> "Timestamp";
        case LAMBDA_START -> "Lambda start";
        case LAMBDA_INCREMENT -> "Lambda increment";
        case LAMBDA_VALUE -> "Lambda value";
        case DIMENSION_NAME -> "Dimension name";
        case DIMENSION_MEANING -> "Dimension description";
        case DIMENSION_START_ID -> "Dimension start ID";
        case DIMENSION_INCREMENT_ID -> "Dimension increment ID";
        case DIMENSION_VALUE_ID -> "Dimension value ID";
        default -> null;
    };
}

private String getDisplayTagName(int tag) {
    return switch (tag) {
        case IMAGE_BOUNDARY -> "Image size";
        case TILE_SYSTEM -> "Tile system";
        case HAS_EXTERNAL_FILE -> "External file present";
        case EXTERNAL_DATA_VOLUME -> "External file volume";
        case TILE_ORIGIN -> "Origin of tile coordinate system";
        case DISPLAY_LIMITS -> "Display limits";
        case STACK_DISPLAY_LUT -> "Stack display LUT";
        case GAMMA_CORRECTION -> "Gamma correction";
        case FRAME_ORIGIN -> "Frame origin (plane coordinates)";
        case FRAME_SCALE -> "Frame scale (plane coordinates)";
        case DISPLAY_COLOR -> "Display color";
        case CREATION_TIME -> "Creation time (UTC)";
        case RWC_FRAME_ORIGIN -> "Origin";
        case RWC_FRAME_SCALE -> "Calibration";
        case RWC_FRAME_UNIT -> "Calibration units";
        case STACK_NAME -> "Layer";
        case CHANNEL_DIM -> "Channel dimension";
        case STACK_TYPE -> "Image Type";
        case LIVE_OVERFLOW -> "Live overflow";
        case IS_TRANSMISSION -> "IS transmission mask";
        case CONTRAST_BRIGHTNESS -> "Contrast and brightness";
        case ACQUISITION_PROPERTIES -> "Acquisition properties";
        case GRADIENT_LUT -> "Gradient LUT";
        case DISPLAY_PROCESSOR_TYPE -> "Display processor type";
        case RENDER_OPERATION_ID -> "Render operation ID";
        case DISPLAY_STACK_ID -> "Displayed stack ID";
        case TRANSPARENCY_ID -> "Transparency ID";
        case THIRD_ID -> "Display third ID";
        case DISPLAY_VISIBLE -> "Display visible";
        case TRANSPARENCY_VALUE -> "Transparency value";
        case DISPLAY_LUT -> "Display LUT";
        case DISPLAY_STACK_INDEX -> "Display stack index";
        case CHANNEL_TRANSPARENCY_VALUE -> "Channel transparency value";
        case CHANNEL_VISIBLE -> "Channel visible";
        case SELECTED_CHANNELS -> "List of selected channels";
        case DISPLAY_GAMMA_CORRECTION -> "Display gamma correction";
        case CHANNEL_GAMMA_CORRECTION -> "Channel gamma correction";
        case DISPLAY_CONTRAST_BRIGHTNESS -> "Display contrast and brightness";
        case CHANNEL_CONTRAST_BRIGHTNESS -> "Channel contrast and brightness";
        case ACTIVE_STACK_DIMENSION -> "Active stack dimension";
        case SELECTED_FRAMES -> "Selected frames";
        case DISPLAYED_LUT_ID -> "Displayed LUT ID";
        case HIDDEN_LAYER -> "Hidden layer";
        case LAYER_XY_FIXED -> "Layer fixed in XY";
        case ACTIVE_LAYER_VECTOR -> "Active layer vector";
        case ACTIVE_LAYER_INDEX_VECTOR -> "Active layer index vector";
        case CHAINED_LAYERS -> "Chained layers";
        case LAYER_SELECTION -> "Layer selection";
        case LAYER_SELECTION_INDEX -> "Layer selection index";
        case CANVAS_COLOR_1 -> "Canvas background color 1";
        case CANVAS_COLOR_2 -> "Canvas background color 2";
        case ORIGINAL_FRAME_RATE -> "Original frame rate (ms)";
        case USE_ORIGINAL_FRAME_RATE -> "Use original frame rate";
        case ACTIVE_CHANNEL -> "Active channel";
        case PLANE_UNIT -> "Plane unit";
        case PLANE_ORIGIN_RWC -> "Origin";
        case PLANE_SCALE_RWC -> "Physical pixel size";
        default -> null;
    };
}

private String getObjectiveTagName(int tag) {
    return switch (tag) {
        case MAGNIFICATION -> "Original magnification";
        case CHANNEL_NAME -> "Channel name";
        case OBJECTIVE_MAG -> "Magnification";
        case NUMERICAL_APERTURE -> "Numerical Aperture";
        case WORKING_DISTANCE -> "Objective Working Distance";
        case OBJECTIVE_NAME -> "Objective Name";
        case OBJECTIVE_TYPE -> "Objective Type";
        case 120065 -> "Objective Description";
        case 120066 -> "Objective Subtype";
        case 120069 -> "Brightness Correction";
        case 120070 -> "Objective Lens";
        case 120075 -> "Objective X Shift";
        case 120076 -> "Objective Y Shift";
        case 120077 -> "Objective Z Shift";
        case 120078 -> "Objective Gear Setting";
        case REFRACTIVE_INDEX -> "Objective Refractive Index";
        default -> null;
    };
}

private String getDeviceTagName(int tag) {
    return switch (tag) {
        case DEVICE_NAME -> "Device Name";
        case 120001 -> "Device Position";
        case 120050 -> "TV Adapter Magnification";
        case 120117 -> "Device Type";
        case DEVICE_ID -> "Device Unit ID";
        case DEVICE_SUBTYPE -> "Device Subtype";
        case 120132 -> "Device Model";
        case DEVICE_MANUFACTURER -> "Device Manufacturer";
        case 121102 -> "Stage Insert Position";
        case 121131 -> "Laser/Lamp Intensity";
        case 120210 -> "Device Configuration Position";
        case 120211 -> "Device Configuration Index";
        default -> null;
    };
}

private String getOtherTagName(int tag) {
    return switch (tag) {
        case COARSE_PYRAMID_LEVEL -> "Coarse pyramid level";
        case EXTRA_SAMPLES -> "Extra samples";
        case DEFAULT_BACKGROUND_COLOR -> "Default background color";
        case VERSION_NUMBER -> "Version number";
        case 34 -> "Product Name";
        case 35 -> "Product Version";
        case 268435456 -> "Units";
        case VALUE -> "Value";
        case 175208 -> "Snapshot Count";
        case 175209 -> "Scanning Time (seconds)";
        case 124000 -> "Aperture Max Mode";
        case CHANNEL_OVERFLOW -> "Channel under/overflow";
        default -> {
            LOGGER.debug("Unhandled tag {}", tag);
            yield null;
        }
    };
}