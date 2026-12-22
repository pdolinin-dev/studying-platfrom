package ru.pdolinin.study.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.pdolinin.study.dto.PlatformDtos.*;
import ru.pdolinin.study.entity.Category;
import ru.pdolinin.study.entity.Profile;
import ru.pdolinin.study.entity.Tag;
import ru.pdolinin.study.entity.User;
import ru.pdolinin.study.repository.CategoryRepository;
import ru.pdolinin.study.repository.ProfileRepository;
import ru.pdolinin.study.repository.TagRepository;
import ru.pdolinin.study.repository.UserRepository;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {
    private static final Sort BY_ID = Sort.by("id");

    private final UserRepository users;
    private final ProfileRepository profiles;
    private final CategoryRepository categories;
    private final TagRepository tags;

    public List<UserView> users() {
        return users.findAll(BY_ID).stream().map(CatalogService::userView).toList();
    }

    public UserView user(long id) {
        return userView(Records.require(users, id, "User"));
    }

    @Transactional
    public UserView createUser(UserInput input) {
        User user = new User();
        user.setRole(input.role());
        applyUserInput(user, input);
        return userView(users.save(user));
    }

    @Transactional
    public UserView updateUser(long id, UserInput input) {
        User user = Records.require(users, id, "User");
        if (user.getRole() != input.role()) {
            throw Records.conflict("A user's role is fixed after registration");
        }
        applyUserInput(user, input);
        return userView(user);
    }

    @Transactional
    public void deleteUser(long id) {
        User user = Records.require(users, id, "User");
        profiles.findByUserId(id).ifPresent(profiles::delete);
        users.delete(user);
    }

    public ProfileView profile(long userId) {
        return profileView(profiles.findByUserId(userId).orElseThrow(() -> Records.missing("Profile for user", userId)));
    }

    @Transactional
    public ProfileView saveProfile(long userId, ProfileInput input) {
        User user = Records.require(users, userId, "User");
        Profile profile = profiles.findByUserId(userId).orElseGet(Profile::new);
        profile.setUser(user);
        profile.setBio(input.bio());
        profile.setAvatarUrl(input.avatarUrl());
        return profileView(profiles.save(profile));
    }

    @Transactional
    public void deleteProfile(long userId) {
        profiles.delete(profiles.findByUserId(userId)
                .orElseThrow(() -> Records.missing("Profile for user", userId)));
    }

    public List<NamedView> categories() {
        return categories.findAll(BY_ID).stream().map(CatalogService::categoryView).toList();
    }

    @Transactional
    public NamedView createCategory(NameInput input) {
        Category category = new Category();
        category.setName(input.name().strip());
        return categoryView(categories.save(category));
    }

    @Transactional
    public NamedView updateCategory(long id, NameInput input) {
        Category category = Records.require(categories, id, "Category");
        category.setName(input.name().strip());
        return categoryView(category);
    }

    @Transactional
    public void deleteCategory(long id) {
        categories.delete(Records.require(categories, id, "Category"));
    }

    public List<NamedView> tags() {
        return tags.findAll(BY_ID).stream().map(CatalogService::tagView).toList();
    }

    @Transactional
    public NamedView createTag(NameInput input) {
        Tag tag = new Tag();
        tag.setName(input.name().strip());
        return tagView(tags.save(tag));
    }

    @Transactional
    public NamedView updateTag(long id, NameInput input) {
        Tag tag = Records.require(tags, id, "Tag");
        tag.setName(input.name().strip());
        return tagView(tag);
    }

    @Transactional
    public void deleteTag(long id) {
        tags.delete(Records.require(tags, id, "Tag"));
    }

    private void applyUserInput(User user, UserInput input) {
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        if (!email.equals(user.getEmail()) && users.existsByEmail(email)) {
            throw Records.conflict("The email is already in use");
        }
        user.setName(input.name().strip());
        user.setEmail(email);
    }

    static UserView userView(User user) {
        return new UserView(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    static NamedView tagView(Tag tag) {
        return new NamedView(tag.getId(), tag.getName());
    }

    private static NamedView categoryView(Category category) {
        return new NamedView(category.getId(), category.getName());
    }

    private static ProfileView profileView(Profile profile) {
        return new ProfileView(profile.getUser().getId(), profile.getBio(), profile.getAvatarUrl());
    }
}
