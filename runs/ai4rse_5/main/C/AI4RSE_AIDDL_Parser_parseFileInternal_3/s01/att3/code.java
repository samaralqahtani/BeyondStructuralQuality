public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	ensureAiddlPathLoaded();
	return parseOrExit(filename, db, freg);
}

private static void ensureAiddlPathLoaded() {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}
}

private static Term parseOrExit(String filename, Container db, FunctionRegistry freg) {
	String parsedFilename = filename;

	try {
		File file = resolveAiddlFile(filename);
		parsedFilename = file.getPath();
		return parseResolvedFile(file, parsedFilename, db, freg);
	} catch (ParseException e) {
		System.err.println("In file " + parsedFilename);
		e.printStackTrace();
		System.exit(1);
	} catch (FileNotFoundException e) {
		e.printStackTrace();
		System.exit(1);
	}

	return null;
}

private static File resolveAiddlFile(String filename) throws FileNotFoundException {
	File file = new File(filename);

	if (file.exists()) {
		return file;
	}

	file = findFileInSearchPaths(filename);
	if (file != null) {
		return file;
	}

	printParsedFiles();
	throw new FileNotFoundException(
			"Could not find " + filename + " locally or in AIDDL_PATH ("
					+ System.getenv("AIDDL_PATH") + ")");
}

private static File findFileInSearchPaths(String filename) {
	File file = existingFile(currentFolder, filename);
	if (file != null) {
		return file;
	}

	String aiddlPath = System.getenv("AIDDL_PATH");
	if (aiddlPath == null) {
		return null;
	}

	for (String path : aiddlPath.split(File.pathSeparator)) {
		file = existingFile(path, filename);
		if (file != null) {
			return file;
		}
	}

	return null;
}

private static File existingFile(String folder, String filename) {
	File file = new File(folder + "/" + filename);
	return file.exists() ? file : null;
}

private static void printParsedFiles() {
	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}
}

private static Term parseResolvedFile(
		File file,
		String filename,
		Container db,
		FunctionRegistry freg) throws FileNotFoundException, ParseException {
	parsedFiles.add(filename);
	logParsing(filename);

	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		Term moduleName = parseModule(file, db, freg);
		registerModule(moduleName, file, filename);
		validateClosedExpression(file);
		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static void logParsing(String filename) {
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static Term parseModule(
		File file,
		Container db,
		FunctionRegistry freg) throws FileNotFoundException, ParseException {
	String content;

	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		content = scanner.next();
	}

	InputStream input = new ByteArrayInputStream(content.getBytes());
	AIDDLParser parser = new AIDDLParser(input);
	return parser.DomainDefinition(db, freg);
}

private static void registerModule(Term moduleName, File file, String filename) {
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