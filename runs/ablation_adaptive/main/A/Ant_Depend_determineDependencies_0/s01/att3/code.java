private void determineDependencies() throws IOException {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
    boolean cacheDirty = false;

    Hashtable<String, Vector<String>> dependencyMap = initializeDependencyMap();
    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();

    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector<String> dependencyList = getDependencyList(dependencyMap, info);

        if (dependencyList == null) {
            dependencyList = analyzeDependencies(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }

        updateAffectedClasses(dependencyList, info);
    }

    classpathDependencies = determineClasspathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private Hashtable<String, Vector<String>> initializeDependencyMap() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    File cacheFile = null;
    boolean cacheFileExists = true;
    long cacheLastModified = Long.MAX_VALUE;

    if (cache != null) {
        cacheFile = new File(cache, CACHE_FILE_NAME);
        cacheFileExists = cacheFile.exists();
        cacheLastModified = cacheFile.lastModified();
        if (cacheFileExists) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private Vector<String> getDependencyList(Hashtable<String, Vector<String>> dependencyMap, ClassFileInfo info) {
    Vector<String> dependencyList = null;

    if (cache != null) {
        if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
            dependencyList = dependencyMap.get(info.className);
        }
    }
    return dependencyList;
}

private Vector<String> analyzeDependencies(ClassFileInfo info) {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    Vector<String> dependencyList = new Vector<>();
    Enumeration<String> depEnum = analyzer.getClassDependencies();

    while (depEnum.hasMoreElements()) {
        String o = depEnum.nextElement();
        dependencyList.addElement(o);
        log("Class " + info.className + " depends on " + o, Project.MSG_DEBUG);
    }
    return dependencyList;
}

private void updateAffectedClasses(Vector<String> dependencyList, ClassFileInfo info) {
    Enumeration<String> depEnum = dependencyList.elements();

    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();
        Hashtable<String, ClassFileInfo> affectedClasses = affectedClassMap.get(dependentClass);

        if (affectedClasses == null) {
            affectedClasses = new Hashtable<>();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private Hashtable<String, Hashtable<File, File>> determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    Hashtable<String, Hashtable<File, File>> classpathDependencies = null;
    Path checkPath = getCheckClassPath();

    if (checkPath != null) {
        classpathDependencies = new Hashtable<>();
        AntClassLoader loader = null;

        try {
            loader = getProject().createClassLoader(checkPath);
            classpathDependencies = getClasspathDependencies(dependencyMap, loader);
        } finally {
            if (loader != null) {
                loader.cleanup();
            }
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
    return classpathDependencies;
}

private Hashtable<String, Hashtable<File, File>> getClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap, AntClassLoader loader) throws IOException {
    Hashtable<String, Hashtable<File, File>> classpathDependencies = new Hashtable<>();
    Hashtable<String, Object> classpathFileCache = new Hashtable<>();
    Object nullFileMarker = new Object();

    for (Enumeration<String> e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        Vector<String> dependencyList = dependencyMap.get(className);
        Hashtable<File, File> dependencies = new Hashtable<>();
        classpathDependencies.put(className, dependencies);
        updateClasspathDependencies(loader, classpathFileCache, nullFileMarker, className, dependencyList, dependencies);
    }
    return classpathDependencies;
}

private void updateClasspathDependencies(AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Object nullFileMarker, String className, Vector<String> dependencyList, Hashtable<File, File> dependencies) throws IOException {
    Enumeration<String> e2 = dependencyList.elements();

    while (e2.hasMoreElements()) {
        String dependency = e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = classpathFileCache.get(dependency);
        classpathFileObject = getClasspathFileObject(loader, nullFileMarker, className, dependency, classpathFileCache, classpathFileObject);

        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(AntClassLoader loader, Object nullFileMarker, String className, String dependency, Hashtable<String, Object> classpathFileCache, Object classpathFileObject) throws IOException {
    if (classpathFileObject == null) {
        classpathFileObject = nullFileMarker;

        if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
            URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
            log("URL is " + classURL, Project.MSG_DEBUG);
            classpathFileObject = getClasspathFileFromURL(className, dependency, classpathFileCache, classpathFileObject, classURL);
        } else {
            log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        }
        classpathFileCache.put(dependency, classpathFileObject);
    }
    return classpathFileObject;
}

private Object getClasspathFileFromURL(String className, String dependency, Hashtable<String, Object> classpathFileCache, Object classpathFileObject, URL classURL) throws IOException {
    if (classURL != null) {
        if (classURL.getProtocol().equals("jar")) {
            classpathFileObject = getClasspathFileFromJarURL(classURL);
        } else if (classURL.getProtocol().equals("file")) {
            classpathFileObject = getClasspathFileFromFileURL(classURL);
        }
        log("Class " + className + " depends on " + classpathFileObject + " due to " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private File getClasspathFileFromJarURL(URL classURL) throws IOException {
    String jarFilePath = classURL.getFile();
    int classMarker = jarFilePath.indexOf('!');
    jarFilePath = jarFilePath.substring(0, classMarker);

    if (jarFilePath.startsWith("file:")) {
        return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
    } else {
        throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
    }
}

private File getClasspathFileFromFileURL(URL classURL) {
    return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
}