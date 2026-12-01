public void printElementDecl(PrintWriter out, Project project,
                             String name, Class<?> element) {
    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper helper = getIntrospectionHelper(project, element);
    if (helper == null) {
        return;
    }

    if (Reference.class.equals(element)) {
        printReferenceDeclaration(out, name);
        return;
    }

    java.util.List<String> nestedElements =
        getNestedElements(helper, element);

    printElementDefinition(out, name, nestedElements);
    printAttributeDefinitions(out, name, helper);
    printNestedElementDefinitions(
        out, project, helper, nestedElements);
}

private IntrospectionHelper getIntrospectionHelper(Project project,
                                                   Class<?> element) {
    try {
        return IntrospectionHelper.getHelper(project, element);
    } catch (Throwable ignored) {
        return null;
    }
}

private void printReferenceDeclaration(PrintWriter out, String name) {
    StringBuilder declaration = new StringBuilder()
        .append("<!ELEMENT ").append(name).append(" EMPTY>")
        .append(LINE_SEP)
        .append("<!ATTLIST ").append(name)
        .append(LINE_SEP).append("          id ID #IMPLIED")
        .append(LINE_SEP).append("          refid IDREF #IMPLIED")
        .append(">").append(LINE_SEP);

    out.println(declaration);
}

private java.util.List<String> getNestedElements(
        IntrospectionHelper helper, Class<?> element) {
    java.util.List<String> elements = new java.util.ArrayList<String>();

    if (helper.supportsCharacters()) {
        elements.add("#PCDATA");
    }
    if (TaskContainer.class.isAssignableFrom(element)) {
        elements.add(TASKS);
    }

    java.util.Enumeration<?> nested = helper.getNestedElements();
    while (nested.hasMoreElements()) {
        elements.add((String) nested.nextElement());
    }

    return elements;
}

private void printElementDefinition(PrintWriter out, String name,
                                    java.util.List<String> elements) {
    StringBuilder declaration = new StringBuilder()
        .append("<!ELEMENT ").append(name).append(' ');

    if (elements.isEmpty()) {
        declaration.append("EMPTY");
    } else {
        appendChoice(declaration, elements);

        if (elements.size() > 1 || !"#PCDATA".equals(elements.get(0))) {
            declaration.append('*');
        }
    }

    declaration.append('>');
    out.println(declaration);
}

private void printAttributeDefinitions(PrintWriter out, String name,
                                       IntrospectionHelper helper) {
    StringBuilder declaration = new StringBuilder()
        .append("<!ATTLIST ").append(name)
        .append(LINE_SEP).append("          id ID #IMPLIED");

    java.util.Enumeration<?> attributes = helper.getAttributes();
    while (attributes.hasMoreElements()) {
        String attributeName = (String) attributes.nextElement();
        if (!"id".equals(attributeName)) {
            appendAttribute(
                declaration,
                attributeName,
                helper.getAttributeType(attributeName));
        }
    }

    declaration.append('>').append(LINE_SEP);
    out.println(declaration);
}

private void appendAttribute(StringBuilder declaration,
                             String attributeName,
                             Class<?> type) {
    declaration.append(LINE_SEP)
        .append("          ")
        .append(attributeName)
        .append(' ');

    appendAttributeType(declaration, type);
    declaration.append("#IMPLIED");
}

private void appendAttributeType(StringBuilder declaration, Class<?> type) {
    if (Boolean.class.equals(type) || Boolean.TYPE.equals(type)) {
        declaration.append(BOOLEAN).append(' ');
    } else if (Reference.class.isAssignableFrom(type)) {
        declaration.append("IDREF ");
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        appendEnumeratedAttributeType(declaration, type);
    } else if (type.isEnum()) {
        appendEnumType(declaration, type);
    } else {
        declaration.append("CDATA ");
    }
}

private void appendEnumeratedAttributeType(StringBuilder declaration,
                                           Class<?> type) {
    try {
        EnumeratedAttribute attribute =
            (EnumeratedAttribute) type.getDeclaredConstructor().newInstance();
        String[] values = attribute.getValues();

        if (values == null || values.length == 0 || !areNmtokens(values)) {
            declaration.append("CDATA ");
        } else {
            appendChoice(declaration, java.util.Arrays.asList(values));
            declaration.append(' ');
        }
    } catch (ReflectiveOperationException ex) {
        declaration.append("CDATA ");
    }
}

private void appendEnumType(StringBuilder declaration, Class<?> type) {
    Object[] constants = type.getEnumConstants();

    if (constants == null || constants.length == 0) {
        declaration.append("CDATA ");
        return;
    }

    java.util.List<String> names =
        new java.util.ArrayList<String>(constants.length);
    for (Object constant : constants) {
        names.add(((Enum<?>) constant).name());
    }

    appendChoice(declaration, names);
    declaration.append(' ');
}

private void appendChoice(StringBuilder declaration,
                          java.util.List<String> values) {
    declaration.append('(');

    for (int i = 0; i < values.size(); i++) {
        if (i > 0) {
            declaration.append(" | ");
        }
        declaration.append(values.get(i));
    }

    declaration.append(')');
}

private void printNestedElementDefinitions(
        PrintWriter out,
        Project project,
        IntrospectionHelper helper,
        java.util.List<String> nestedElements) {
    for (String nestedName : nestedElements) {
        if (isConcreteNestedElement(nestedName)) {
            printElementDecl(
                out,
                project,
                nestedName,
                helper.getElementType(nestedName));
        }
    }
}

private boolean isConcreteNestedElement(String name) {
    return !"#PCDATA".equals(name)
        && !TASKS.equals(name)
        && !TYPES.equals(name);
}