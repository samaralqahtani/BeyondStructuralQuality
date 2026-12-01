private void determineDependencies() throws IOException {
    initializeMaps();
    Hashtable<String, Vector<String>> dependencyMap = readDependencyCache();

    Enumeration<ClassFileInfo> classfileEnum = getClassFiles(destPath).elements();
    while (classfileEnum.hasMoreElements()) {
        ClassFileInfo info = classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector<String> dependencyList = getDependencyList(info, dependencyMap);
        processDependencies(info, dependencyList, dependencyMap);
    }

    determineClasspathDependencies(dependencyMap);

    if (cache != null && cacheDirty) {
        writeCachedDependencies(dependencyMap);
    }
}

private void initializeMaps() {
    affectedClassMap = new Hashtable<>();
    classFileInfoMap = new Hashtable<>();
    cacheDirty = false;
}

private Hashtable<String, Vector<String>> readDependencyCache() throws IOException {
    Hashtable<String, Vector<String>> dependencyMap = new Hashtable<>();
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    return dependencyMap;
}

private Vector<String> getDependencyList(ClassFileInfo info, Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    Vector<String> dependencyList = null;
    if (cache != null) {
        dependencyList = getDependencyListFromCache(info, dependencyMap);
    }
    if (dependencyList == null) {
        dependencyList = getDependencyListFromClassFile(info);
        cacheDirty = true;
        dependencyMap.put(info.className, dependencyList);
    }
    return dependencyList;
}

private Vector<String> getDependencyListFromCache(ClassFileInfo info, Hashtable<String, Vector<String>> dependencyMap) {
    File cacheFile = new File(cache, CACHE_FILE_NAME);
    if (cacheFile.exists() && cacheFile.lastModified() > info.absoluteFile.lastModified()) {
        return (Vector<String>) dependencyMap.get(info.className);
    }
    return null;
}

private Vector<String> getDependencyListFromClassFile(ClassFileInfo info) throws IOException {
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

private void processDependencies(ClassFileInfo info, Vector<String> dependencyList, Hashtable<String, Vector<String>> dependencyMap) {
    Enumeration<String> depEnum = dependencyList.elements();
    while (depEnum.hasMoreElements()) {
        String dependentClass = depEnum.nextElement();
        Hashtable<String, ClassFileInfo> affectedClasses = (Hashtable<String, ClassFileInfo>) affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable<>();
            affectedClassMap.put(dependentClass, affectedClasses);
        }
        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void determineClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    if (checkPath != null) {
        classpathDependencies = new Hashtable<>();
        try (AntClassLoader loader = getProject().createClassLoader(checkPath)) {
            processClasspathDependencies(dependencyMap, loader);
        }
    } else {
        log("No classpath to check", Project.MSG_DEBUG);
    }
}

private void processClasspathDependencies(Hashtable<String, Vector<String>> dependencyMap, AntClassLoader loader) throws IOException {
    Hashtable<String, Object> classpathFileCache = new Hashtable<>();
    Object nullFileMarker = new Object();
    for (Enumeration<String> e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = e.nextElement();
        log("Determining classpath dependencies for " + className, Project.MSG_DEBUG);
        Vector<String> dependencyList = dependencyMap.get(className);
        Hashtable<File, File> dependencies = new Hashtable<>();
        classpathDependencies.put(className, dependencies);
        processClasspathDependencyList(dependencyList, className, loader, classpathFileCache, dependencies, nullFileMarker);
    }
}

private void processClasspathDependencyList(Vector<String> dependencyList, String className, AntClassLoader loader, Hashtable<String, Object> classpathFileCache, Hashtable<File, File> dependencies, Object nullFileMarker) throws IOException {
    Enumeration<String> e2 = dependencyList.elements();
    while (e2.hasMoreElements()) {
        String dependency = e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        Object classpathFileObject = classpathFileCache.get(dependency);
        if (classpathFileObject == null) {
            classpathFileObject = getClasspathFileObject(dependency, loader, nullFileMarker);
            classpathFileCache.put(dependency, classpathFileObject);
        }
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile, Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(String dependency, AntClassLoader loader, Object nullFileMarker) throws IOException {
    Object classpathFileObject = nullFileMarker;
    if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
        URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
        log("URL is " + classURL, Project.MSG_DEBUG);
        if (classURL != null) {
            classpathFileObject = getClasspathFileFromURL(classURL);
            log("Class " + dependency + " depends on " + classpathFileObject + " due to " + dependency, Project.MSG_DEBUG);
        }
    } else {
        log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
    }
    return classpathFileObject;
}

private Object getClasspathFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        return getClasspathFileFromJarURL(classURL);
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    return null;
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