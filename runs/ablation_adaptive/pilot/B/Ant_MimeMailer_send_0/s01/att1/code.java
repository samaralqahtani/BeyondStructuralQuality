public void send() {
    try {
        Session session = createMailSession();
        MimeMessage msg = createMimeMessage(session);
        addAttachmentsToMessage(msg);
        sendMailMessage(session, msg);
    } catch (MessagingException | IOException e) {
        throw new BuildException(GENERIC_ERROR, e);
    }
}

private Session createMailSession() {
    Properties props = createMailProperties();
    Authenticator auth = createAuthenticator();
    return Session.getInstance(props, auth);
}

private Properties createMailProperties() {
    Properties props = new Properties();
    props.put("mail.smtp.host", host);
    props.put("mail.smtp.port", String.valueOf(port));
    if (SSL) {
        addSSLProperties(props);
    }
    if (user != null || password != null) {
        props.put("mail.smtp.auth", "true");
    }
    if (isStartTLSEnabled()) {
        props.put("mail.smtp.starttls.enable", "true");
    }
    return props;
}

private void addSSLProperties(Properties props) {
    try {
        Provider p = (Provider) Class.forName("com.sun.net.ssl.internal.ssl.Provider").newInstance();
        Security.addProvider(p);
    } catch (Exception e) {
        throw new BuildException("could not instantiate ssl security provider, check that you have JSSE in your classpath");
    }
    props.put("mail.smtp.socketFactory.class", SSL_FACTORY);
    props.put("mail.smtp.socketFactory.fallback", "false");
    if (isPortExplicitlySpecified()) {
        props.put("mail.smtp.socketFactory.port", String.valueOf(port));
    }
}

private Authenticator createAuthenticator() {
    return user != null || password != null ? new SimpleAuthenticator(user, password) : null;
}

private MimeMessage createMimeMessage(Session session) throws MessagingException, UnsupportedEncodingException {
    MimeMessage msg = new MimeMessage(session);
    msg.setFrom(createFromAddress());
    msg.setReplyTo(internetAddresses(replyToList));
    msg.setRecipients(Message.RecipientType.TO, internetAddresses(toList));
    msg.setRecipients(Message.RecipientType.CC, internetAddresses(ccList));
    msg.setRecipients(Message.RecipientType.BCC, internetAddresses(bccList));
    setMailMessageCharset(msg);
    if (subject != null) {
        msg.setSubject(subject, message.getCharset());
    }
    msg.addHeader("Date", getDate());
    addHeadersToMessage(msg);
    return msg;
}

private InternetAddress createFromAddress() throws UnsupportedEncodingException {
    return from.getName() == null ? new InternetAddress(from.getAddress()) : new InternetAddress(from.getAddress(), from.getName());
}

private void setMailMessageCharset(MimeMessage msg) throws MessagingException {
    String charset = parseCharSetFromMimeType(message.getMimeType());
    if (charset == null) {
        charset = message.getCharset() == null ? DEFAULT_CHARSET : message.getCharset();
    }
    message.setCharset(charset);
    msg.setContent(message.getContent(), message.getMimeType());
}

private void addHeadersToMessage(MimeMessage msg) throws MessagingException {
    if (headers != null) {
        for (Object header : headers) {
            Header h = (Header) header;
            msg.addHeader(h.getName(), h.getValue());
        }
    }
}

private void addAttachmentsToMessage(MimeMessage msg) throws MessagingException, IOException {
    MimeMultipart attachments = new MimeMultipart();
    MimeBodyPart textbody = new MimeBodyPart();
    textbody.setDataHandler(new DataHandler(new StringDataSource(message.getContent(), message.getMimeType(), message.getCharset())));
    attachments.addBodyPart(textbody);
    for (Object fileObj : files) {
        File file = (File) fileObj;
        MimeBodyPart body = new MimeBodyPart();
        if (!file.exists() || !file.canRead()) {
            throw new BuildException("File \"" + file.getAbsolutePath() + "\" does not exist or is not readable.");
        }
        FileDataSource fileData = new FileDataSource(file);
        DataHandler fileDataHandler = new DataHandler(fileData);
        body.setDataHandler(fileDataHandler);
        body.setFileName(file.getName());
        attachments.addBodyPart(body);
    }
    msg.setContent(attachments);
}

private void sendMailMessage(Session session, MimeMessage msg) throws MessagingException {
    try {
        Transport transport = session.getTransport(SSL ? "smtps" : "smtp");
        transport.connect(host, user, password);
        transport.sendMessage(msg, msg.getAllRecipients());
    } catch (SendFailedException sfe) {
        handleSendFailedException(sfe);
    }
}

private void handleSendFailedException(SendFailedException sfe) {
    if (!shouldIgnoreInvalidRecipients()) {
        throw new BuildException(GENERIC_ERROR, sfe);
    } else if (sfe.getValidSentAddresses() == null || sfe.getValidSentAddresses().length == 0) {
        throw new BuildException("Couldn't reach any recipient", sfe);
    } else {
        handleInvalidAddresses(sfe);
    }
}

private void handleInvalidAddresses(SendFailedException sfe) {
    Address[] invalid = sfe.getInvalidAddresses() == null ? new Address[0] : sfe.getInvalidAddresses();
    for (Address address : invalid) {
        didntReach(address, "invalid", sfe);
    }
    Address[] validUnsent = sfe.getValidUnsentAddresses() == null ? new Address[0] : sfe.getValidUnsentAddresses();
    for (Address address : validUnsent) {
        didntReach(address, "valid", sfe);
    }
}