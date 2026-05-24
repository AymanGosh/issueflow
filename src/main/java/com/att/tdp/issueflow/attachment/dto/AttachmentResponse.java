package com.att.tdp.issueflow.attachment.dto;

import com.att.tdp.issueflow.attachment.Attachment;
import lombok.Getter;

@Getter
public class AttachmentResponse {

    private final Long id;
    private final String filename;
    private final String contentType;
    private final Long fileSize;
    private final String filePath;

    private AttachmentResponse(Attachment attachment) {
        this.id = attachment.getId();
        this.filename = attachment.getFilename();
        this.contentType = attachment.getContentType();
        this.fileSize = attachment.getFileSize();
        this.filePath = attachment.getFilePath();
    }

    public static AttachmentResponse from(Attachment attachment) {
        return new AttachmentResponse(attachment);
    }
}
