public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    try {
        File file = locateFile(filename);
        
        if (!file.exists()) {
            printParsedFiles();
            throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
        }

        String absolutePath = file.getAbsolutePath();
        parsedFiles.add(absolutePath);
        if (verbose) {
            System.out.println("Parsing: " + absolutePath);
        }

        String content = readFileContent(file);
        String prevFolder = currentFolder;
        currentFolder = file.getParent();

        Term moduleName = parseContent(content, db, freg);
        
        updateModuleMaps(moduleName, file, absolutePath);
        
        validateParseResult(file);

        currentFolder = prevFolder;
        return moduleName;
    } catch (ParseException e) {
        handleParseException(e, filename);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(e);
    } catch (Exception e) {
        handleGenericException(e);
    }
    
    return null;
}

private static File locateFile(String filename) {
    File file = new File(filename);
    if (file.exists()) {
        return file;
    }

    String separator = getOSSeparator();
    List<String> paths = buildSearchPaths(separator);
    
    for (String path : paths) {
        File candidate = new File(path, filename);
        if (candidate.exists()) {
            return candidate;
        }
    }
    
    return file;
}

private static String getOSSeparator() {
    String os = System.getProperty("os.name");
    return os.toLowerCase().contains("win") ? ";" : ":";
}

private static List<String> buildSearchPaths(String separator) {
    List<String> paths = new ArrayList<>();
    paths.add(currentFolder);
    
    String aiddlPathStr = System.getenv("AIDDL_PATH");
    if (aiddlPathStr != null) {
        Collections.addAll(paths, aiddlPathStr.split(separator));
    }
    
    return paths;
}

private static String readFileContent(File file) throws FileNotFoundException {
    Scanner scanner = new Scanner(file);
    try {
        scanner.useDelimiter("\\Z");
        return scanner.hasNext() ? scanner.next() : "";
    } finally {
        scanner.close();
    }
}

private static Term parseContent(String content, Container db, FunctionRegistry freg) throws ParseException {
    InputStream inStream = new ByteArrayInputStream(content.getBytes());
    AIDDLParser aiddlParser = new AIDDLParser(inStream);
    try {
        return aiddlParser.DomainDefinition(db, freg);
    } finally {
        try {
            inStream.close();
        } catch (IOException e) {
            // Ignore close exception as per original behavior
        }
    }
}

private static void updateModuleMaps(Term moduleName, File file, String originalFilename) {
    Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
    Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
    Parser.pathModuleMap.put(originalFilename, moduleName);
}

private static void validateParseResult(File file) throws ParseException {
    if (open) {
        throw new ParseException("Unclosed expression in: " + file);
    }
}

private static void printParsedFiles() {
    parsedFiles.forEach(System.err::println);
}

private static void handleParseException(ParseException e, String filename) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleFileNotFoundException(FileNotFoundException e) {
    e.printStackTrace();
    System.exit(1);
}

private static void handleGenericException(Exception e) {
    e.printStackTrace();
    System.exit(1);
}