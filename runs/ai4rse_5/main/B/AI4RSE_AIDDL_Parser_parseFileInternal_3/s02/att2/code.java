private static void ensureAiddlPathLoaded() {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}
}

private static File resolveFile(String filename) throws FileNotFoundException {
	File file = new File(filename);
	if (file.exists()) {
		return file;
	}

	String aiddlPath = System.getenv("AIDDL_PATH");
	List<String> searchPaths = new ArrayList<>();
	searchPaths.add(currentFolder);

	if (aiddlPath != null) {
		Collections.addAll(searchPaths, aiddlPath.split(File.pathSeparator));
	}

	for (String searchPath : searchPaths) {
		File candidate = new File(searchPath, filename);
		if (candidate.exists()) {
			return candidate;
		}
	}

	printParsedFiles();
	throw new FileNotFoundException(
			"Could not find " + filename
			+ " locally or in AIDDL_PATH (" + aiddlPath + ")");
}

private static void printParsedFiles() {
	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}
}

private static String readFile(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static void logParsing(String filename) {
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static Term parseResolvedFile(
		File file,
		Container db,
		FunctionRegistry freg) throws FileNotFoundException, ParseException {
	String filename = file.getPath();
	parsedFiles.add(filename);
	logParsing(filename);

	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		Term moduleName = parseContent(readFile(file), db, freg);
		registerModule(moduleName, file, filename);
		validateClosedExpression(file);
		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static Term parseContent(
		String content,
		Container db,
		FunctionRegistry freg) throws ParseException {
	InputStream input = new ByteArrayInputStream(content.getBytes());
	return new AIDDLParser(input).DomainDefinition(db, freg);
}

private static void registerModule(
		Term moduleName,
		File file,
		String filename) {
	File absoluteFile = file.getAbsoluteFile();
	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getPath());
	pathModuleMap.put(filename, moduleName);
}

private static void validateClosedExpression(File file) throws ParseException {
	if (open) {
		throw new ParseException("Unclosed expression in: " + file);
	}
}

private static Term parseFileOrExit(
		String filename,
		Container db,
		FunctionRegistry freg) {
	try {
		return parseResolvedFile(resolveFile(filename), db, freg);
	} catch (ParseException exception) {
		System.err.println("In file " + filename);
		exception.printStackTrace();
		System.exit(1);
	} catch (FileNotFoundException exception) {
		exception.printStackTrace();
		System.exit(1);
	}
	return null;
}

public static Term parseFileInternal(
		String filename,
		Container db,
		FunctionRegistry freg) {
	ensureAiddlPathLoaded();
	return parseFileOrExit(filename, db, freg);
}