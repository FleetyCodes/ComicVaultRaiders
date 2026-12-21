package com.comicvaultraiders.comicvaultraiders.service;

import com.comicvaultraiders.comicvaultraiders.dto.UserXComicsDto;
import com.comicvaultraiders.comicvaultraiders.dto.filter.UserComicFilter;
import com.comicvaultraiders.comicvaultraiders.entity.Comic;
import com.comicvaultraiders.comicvaultraiders.entity.User;
import com.comicvaultraiders.comicvaultraiders.entity.UserXComics;
import com.comicvaultraiders.comicvaultraiders.repository.UserRepository;
import com.comicvaultraiders.comicvaultraiders.repository.UserXComicsRepo;
import com.comicvaultraiders.comicvaultraiders.specification.UserComicSpecs;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserComicsService {

    private final UserXComicsRepo userXComicsRepo;
    private final UserRepository userRepository;
    private final UserService userService;

    public UserComicsService(UserXComicsRepo userXComicsRepo, UserRepository userRepository, UserService userService) {
        this.userXComicsRepo = userXComicsRepo;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    public List<UserXComicsDto> getUserComics(Long userId) {
        try{
            User tmpUser = userRepository.findUserById(userId);
            return tmpUser.getUserXComics().stream()
                    .map(uxc -> new UserXComicsDto(uxc))
                    .toList();
        }catch(Exception e){
            return null;
        }
    }

    @Transactional
    public void removeUserComic(Long userXComicId) {
        userXComicsRepo.deleteById(userXComicId);
    }

    @Transactional
    public UserXComicsDto addUserComics(Long userId, Comic comic, UserXComics newComic) {
        UserXComics userXComics = new UserXComics();
        Optional<User> user = userService.getUserById(userId);
        if(user.isPresent()){
            userXComics.setUser(user.get());
        }else{
            throw new EntityNotFoundException();
        }
        userXComics.setComic(comic);
        userXComics.setArtRate(newComic.getArtRate()==null ? 0L : newComic.getArtRate());
        userXComics.setPanelRate(newComic.getPanelRate()==null ? 0L : newComic.getPanelRate());
        userXComics.setStoryRate(newComic.getStoryRate()==null ? 0L : newComic.getStoryRate());
        userXComics.setWishlisted(newComic.getWishlisted()!=null && newComic.getWishlisted());
        userXComics.setPositiveDescription(newComic.getPositiveDescription()==null ? "" : newComic.getPositiveDescription());
        userXComics.setNegativeDescription(newComic.getNegativeDescription()==null ? "" : newComic.getNegativeDescription());
        UserXComics saveUserComic = userXComicsRepo.save(userXComics);
        return new UserXComicsDto(saveUserComic);
    }

    public Page<UserXComicsDto> getUserFilteredComics(UserComicFilter filter, Pageable pageable) {
        Specification<UserXComics> spec = UserComicSpecs.withFilters(filter);
        return  userXComicsRepo.findAll(spec, pageable).map(UserXComicsDto::new);
    }
}
