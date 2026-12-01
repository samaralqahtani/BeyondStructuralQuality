public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	try {
		ResolvedFile resolvedFile = resolveFile(filename);
		return parseResolvedFile(resolvedFile, db, freg);
	} catch (ParseException e) {
		System.err.println("In file " + filename);
		e.printStackTrace();
		System.exit(1);
	} catch (FileNotFoundException e) {
		e.printStackTrace();
		System.exit(1);
	}

	return null;
}

private static ResolvedFile resolveFile(String filename) throws FileNotFoundException {
	File file = new File(filename);

	if (file.exists()) {
		return new ResolvedFile(filename, file);
	}

	String aiddlPath = System.getenv("AIDDL_PATH");
	for (String path : getSearchPaths(aiddlPath)) {
		File candidate = new File(path, filename);
		if (candidate.exists()) {
			return new ResolvedFile(candidate.getPath(), candidate);
		}
	}

	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}

	throw new FileNotFoundException(
			"Could not find " + filename
					+ " locally or in AIDDL_PATH (" + aiddlPath + ")");
}

private static List<String> getSearchPaths(String aiddlPath) {
	List<String> paths = new ArrayList<>();
	paths.add(currentFolder);

	if (aiddlPath != null) {
		for (String path : aiddlPath.split(
				java.util.regex.Pattern.quote(File.pathSeparator))) {
			paths.add(path);
		}
	}

	return paths;
}

private static Term parseResolvedFile(
		ResolvedFile resolvedFile,
		Container db,
		FunctionRegistry freg)
		throws FileNotFoundException, ParseException {

	parsedFiles.add(resolvedFile.filename);

	if (verbose) {
		System.out.println("Parsing: " + resolvedFile.filename);
	}

	String content = readFile(resolvedFile.file);
	String previousFolder = currentFolder;
	currentFolder = resolvedFile.file.getParent();

	try {
		InputStream input = new ByteArrayInputStream(content.getBytes());
		AIDDLParser parser = new AIDDLParser(input);
		Term moduleName = parser.DomainDefinition(db, freg);

		registerModule(resolvedFile, moduleName);

		if (open) {
			throw new ParseException(
					"Unclosed expression in: " + resolvedFile.file);
		}

		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static String readFile(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static void registerModule(
		ResolvedFile resolvedFile,
		Term moduleName) {

	File absoluteFile = resolvedFile.file.getAbsoluteFile();

	Parser.modulePathMap.put(
			moduleName,
			absoluteFile.getParent() + "/");
	Parser.moduleFileMap.put(
			moduleName,
			absoluteFile.getPath());
	Parser.pathModuleMap.put(
			resolvedFile.filename,
			moduleName);
}

private static final class ResolvedFile {
	private final String filename;
	private final File file;

	private ResolvedFile(String filename, File file) {
		this.filename = filename;
		this.file = file;
	}
}