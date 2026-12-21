package com.comicvaultraiders.comicvaultraiders.integration.ai.tools;

import com.comicvaultraiders.comicvaultraiders.dto.ComicDto;
import com.comicvaultraiders.comicvaultraiders.service.ComicBulkCreateQueueService;
import com.comicvaultraiders.comicvaultraiders.service.ComicService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ComicTools {
    private final ComicService comicService;
    private final ComicBulkCreateQueueService comicBulkCreateQueueService;

    public ComicTools(ComicService comicService, ComicBulkCreateQueueService comicBulkCreateQueueService) {
        this.comicService = comicService;
        this.comicBulkCreateQueueService = comicBulkCreateQueueService;
    }

    @Tool(description = "Returns a comic's data by its ID")
    public ComicDto getComicById(Long id) {
        return comicService.getComicById(id).map(ComicDto::new).orElseThrow(() -> new RuntimeException("Comic not found with id: " + id));
    }

    @Tool(description = "Returns comics by filter. searchBy parameter can be used for Author or Title based search.")
    public List<ComicDto> getFilteredComics(String searchBy) {
        Pageable pageable = Pageable.unpaged();
        return comicService.getFilteredComics(pageable, searchBy).stream().toList();
    }

    @Tool(description = "An automatic job regularly creates comics in the database based on the given keywords")
    public List<String> findAllKeywords(){
        return comicBulkCreateQueueService.findAll().stream().map(m -> m.getKeyword()).toList();
    }

    @Tool(description = "system will set keyword in queue, and will create comics in database based on keyword. method return 1 in case of success, 0 if keyword already in queue")
    public Integer setKeywordInAutomaticScraperQueue(String keyword){
        return comicBulkCreateQueueService.putKeyWordInQueue(keyword);
    }

    @Tool(description = "recommends a random comic")
    public ComicDto recommendRandomComic(){
        return comicService.recommendRandomComic();
    }

    /*
    These Tools are too huge for a smaller, localhost model. Needs smaller, more specific Tools to do the job.
    @Tool(description = "Returns all comics from the database")
    public List<ComicDto> getAllComics() {
        return comicService.getAllComics().stream()
                .map(ComicDto::new)
                .toList();
    }

    @Tool(description = "Returns every comics which the current user does not have in his/her collection")
    public List<ComicDto> getAllComicsWithoutUser(Long userId){
        return comicService.getAllComicsWithoutUser(userId);
    }
    */
}
