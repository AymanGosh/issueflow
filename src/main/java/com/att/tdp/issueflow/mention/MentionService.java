package com.att.tdp.issueflow.mention;

import com.att.tdp.issueflow.comment.Comment;
import com.att.tdp.issueflow.comment.dto.CommentResponse;
import com.att.tdp.issueflow.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class MentionService {

    private static final Pattern MENTION_PATTERN = Pattern.compile("@(\\w+)");

    private final MentionRepository mentionRepository;
    private final UserRepository userRepository;

    public void syncMentions(Comment comment) {
        comment.getMentions().clear();

        Set<String> seen = new HashSet<>();
        Matcher matcher = MENTION_PATTERN.matcher(comment.getContent());
        while (matcher.find()) {
            String username = matcher.group(1).toLowerCase();
            if (seen.add(username)) {
                userRepository.findByUsernameIgnoreCase(username).ifPresent(user -> {
                    Mention mention = new Mention();
                    mention.setComment(comment);
                    mention.setUser(user);
                    comment.getMentions().add(mention);
                });
            }
        }
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getMentionsForUser(Long userId) {
        return mentionRepository
                .findAllByUserIdOrderByCommentCreatedAtDesc(userId, Pageable.unpaged())
                .getContent()
                .stream()
                .map(m -> CommentResponse.from(m.getComment()))
                .toList();
    }
}
