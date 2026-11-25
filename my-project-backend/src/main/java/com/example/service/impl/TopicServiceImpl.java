package com.example.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.entity.dto.*;
import com.example.entity.vo.request.AddCommentVO;
import com.example.entity.vo.request.TopicCreateVO;
import com.example.entity.vo.request.TopicUpdateVO;
import com.example.entity.vo.response.CommentVO;
import com.example.entity.vo.response.TopicDetailVO;
import com.example.entity.vo.response.TopicPreviewVO;
import com.example.entity.vo.response.TopicTopVO;
import com.example.mapper.*;
import com.example.service.NotificationService;
import com.example.service.TopicService;
import com.example.utils.CacheUtils;
import com.example.utils.Const;
import com.example.utils.FlowUtils;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.sql.Wrapper;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
public class TopicServiceImpl extends ServiceImpl<TopicMapper, Topic> implements TopicService {

    @Resource
    TopicTypeMapper mapper;

    @Resource
    FlowUtils flowUtils;

    @Resource
    CacheUtils cacheUtils;

    @Resource
    AccountMapper accountMapper;

    @Resource
    AccountDetailsMapper accountDetailsMapper;

    @Resource
    AccountPrivacyMapper accountPrivacyMapper;

    @Resource
    StringRedisTemplate template;

    @Resource
    TopicCommentMapper commentMapper;

    @Resource
    NotificationService notificationService;

    private Set<Integer> types = null;
    @Autowired
    private TopicCommentMapper topicCommentMapper;

    @PostConstruct
    private void initTypes() {
        types = this.listTypes().stream().map(TopicType::getId).collect(Collectors.toSet());
    }

    @Override
    public List<TopicType> listTypes() {
        return mapper.selectList(null);
    }

    @Override
    public String createTopic(int uid, TopicCreateVO vo) {
        if(!textLimitCheck(vo.getContent(), 10000))
            return "字数超过限制";
        if(!types.contains(vo.getType()))
            return "文章类型非法";
        String key = Const.FORUM_TOPIC_CREATE_COUNTER + uid;
        if(!flowUtils.limitPeriodCounterCheck(key, 10, 3600))
            return "发文过于频繁";
        Topic topic = new Topic();
        BeanUtils.copyProperties(vo, topic);
        topic.setContent(vo.getContent().toJSONString());
        topic.setUid(uid);
        topic.setTime(new Date());
        if(this.save(topic)) {
            cacheUtils.deleteCachePattern(Const.FORUM_TOPIC_PREVIEW_CACHE + "*");
            return null;
        } else {
            return "内部错误，请联系管理员";
        }
    }

    // 管理员接口，分页查询所有帖子，不区分类型
    @Override
    public JSONObject listAllTopicsByPage(int page, int size) {
        Page<Topic> topicPage = baseMapper.selectPage(Page.of(page, size),
                Wrappers.<Topic>query().select("id", "title", "uid", "type", "time", "top")
                .orderByDesc("time"));
        List<TopicPreviewVO> list = topicPage.getRecords().stream().map(this::resolveToPreview).toList();
        JSONObject object = new JSONObject();
        object.put("total", topicPage.getTotal());
        object.put("list", list);
        return object;
    }

    // 前台接口，分页查询帖子，可以选择帖子类型（type=0时查询全部类型），返回预览信息
    @Override
    public List<TopicPreviewVO> listTopicByPage(int pageNumber, int type) {
        // 先从 Redis 缓存取，缓存 key 格式是 forum:topic:preview:{页码}:{类型}
        String key = Const.FORUM_TOPIC_PREVIEW_CACHE + pageNumber + ":" + type;
        List<TopicPreviewVO> list = cacheUtils.takeListFromCache(key, TopicPreviewVO.class);
        if(list != null) return list;   //缓存命中，直接返回
        // 缓存未命中，查数据库
        Page<Topic> page = Page.of(pageNumber, 10);
        if(type == 0){
            baseMapper.selectPage(page, Wrappers.<Topic>query().orderByDesc("time"));
        } else {
            baseMapper.selectPage(page, Wrappers.<Topic>query().eq("type", type).orderByDesc("time"));
        }
        List<Topic> topics = page.getRecords();
        if(topics.isEmpty())
            return null;
        list = topics.stream().map(this::resolveToPreview).toList();
        // 将结果存入 Redis 缓存，设置过期时间为 60 秒
        cacheUtils.saveListToCache(key, list, 60);
        return list;
    }

    @Override
    public List<TopicTopVO> listTopTopics() {
        List<Topic> topics = baseMapper.selectList(Wrappers.<Topic>query()
                .select("id",  "title", "time")
                .eq("top", 1));
        return topics.stream().map(topic -> {
            TopicTopVO vo = new TopicTopVO();
            BeanUtils.copyProperties(topic, vo);
            return vo;
        }).toList();
    }

    // 查询帖子详情，包含：帖子内容、作者信息（根据隐私设置）、点赞数、收藏数、评论数，以及当前用户的点赞和收藏状态
    @Override
    public TopicDetailVO getTopic(int tid, int uid) {
        TopicDetailVO vo = new TopicDetailVO();
        Topic topic = baseMapper.selectById(tid);
        BeanUtils.copyProperties(topic, vo);
        TopicDetailVO.Interact interact = new TopicDetailVO.Interact(
                hasInteract(tid, uid,"like"),
                hasInteract(tid, uid, "collect")
        );
        vo.setInteract(interact);
        TopicDetailVO.User user = new TopicDetailVO.User();
        if(topic.getType() == 4) {
            user.setId(topic.getUid());
            user.setUsername("匿名用户");
            user.setAvatar(null);
            vo.setUser(user);
        } else {
            vo.setUser(this.fillUserDetailsByPrivacy(user, topic.getUid()));
        }
        vo.setComments(commentMapper.selectCount(Wrappers.<TopicComment>query().eq("tid", tid)));
        return vo;
    }

    /**
     * 点赞、收藏等更新频繁的数据用Redis做缓存并在合适时机一次性入库
     * 数据更新到来时创建定时任务，一段时间后执行
     * 从而缓解MySQL压力，如果任务期间有新的更新，仅更新Redis不创建新的延时任务
     * Hash表过滤相同数据
     */
    @Override
    public void interact(Interact interact, boolean state) {
        String type = interact.getType();
        synchronized (type.intern()) {
            template.opsForHash().put(type, interact.toKey(), Boolean.toString(state));
            this.saveInteractSchedule(type);
        }
    }

    @Override
    public List<TopicPreviewVO> listTopicCollects(int uid) {
        return baseMapper.collectTopics(uid)
                .stream()
                .map(topic -> {
                    TopicPreviewVO vo = new TopicPreviewVO();
                    BeanUtils.copyProperties(topic, vo);
                    return vo;
                })
                .toList();
    }

    @Override
    public String updateTopic(int uid, TopicUpdateVO vo) {
        if(!textLimitCheck(vo.getContent(), 10000))
            return "字数超过限制";
        if(!types.contains(vo.getType()))
            return "文章类型非法";
        baseMapper.update(null, Wrappers.<Topic>update()
                .eq("uid", uid)
                .eq("id", vo.getId())
                .set("title", vo.getTitle())
                .set("content", vo.getContent().toString())
                .set("type", vo.getType())
        );
        return null;
    }

    @Override
    public String createComment(int uid, AddCommentVO vo) {
        if(!textLimitCheck(JSONObject.parseObject(vo.getContent()), 2000))
            return "字数超过限制";
        String key = Const.FORUM_TOPIC_COMMENT_COUNTER + uid;
        if(!flowUtils.limitPeriodCounterCheck(key, 2, 60))
            return "评论过于频繁";
        TopicComment comment = new TopicComment();
        comment.setUid(uid);
        BeanUtils.copyProperties(vo, comment);
        comment.setTime(new Date());
        commentMapper.insert(comment);
        Topic topic = baseMapper.selectById(vo.getTid());
        Account account = accountMapper.selectById(uid);
        if(vo.getQuote() > 0) {
            TopicComment com = commentMapper.selectById(vo.getQuote());
            if(!Objects.equals(account.getId(), com.getUid())) {
                notificationService.addNotification(
                        com.getUid(),
                        "您有新的评论回复",
                        account.getUsername() + "回复了您的评论",
                        "success", "/index/topic-detail/" + com.getTid()
                );
            }
        } else if (!Objects.equals(account.getId(), topic.getUid())) {
            notificationService.addNotification(
                    topic.getUid(),
                    "您有新的帖子回复",
                    account.getUsername() + "回复了您的帖子：" + topic.getTitle(),
                    "success", "/index/topic-detail/" + topic.getId()
            );
        }
        return null;
    }

    // 查询帖子评论，分页返回评论列表，评论包含：评论内容、作者信息（根据隐私设置）和被引用的评论内容（如果有的话）。匿名帖的评论需要特殊处理
    @Override
    public List<CommentVO> comments(int tid, int pageNumber) {
        Page<TopicComment> page = Page.of(pageNumber, 10);
        commentMapper.selectPage(page, Wrappers.<TopicComment>query().eq("tid", tid));
        Topic topic = baseMapper.selectById(tid);
        boolean anonymous = topic != null && topic.getType() == 4;
        // 匿名帖子：为每个 uid 分配固定编号（1, 2, 3...），按首次评论时间排序
        Map<Integer, Integer> anonymousIdMap = new LinkedHashMap<>();
        if (anonymous) {
            List<TopicComment> allComments = commentMapper.selectList(
                    Wrappers.<TopicComment>query().eq("tid", tid).orderByAsc("time"));
            Set<Integer> seen = new LinkedHashSet<>();
            for (TopicComment c : allComments) {
                seen.add(c.getUid());
            }
            // 帖主编号为 1
            if (topic.getUid() != 0) {
                seen.remove(topic.getUid());
                anonymousIdMap.put(topic.getUid(), 1);
            }
            int num = 2;
            for (Integer uid : seen) {
                anonymousIdMap.put(uid, num++);
            }
        }
        Map<Integer, Integer> finalMap = anonymousIdMap;
        return page.getRecords().stream().map(dto -> {
            CommentVO vo = new CommentVO();
            BeanUtils.copyProperties(dto, vo);
            if (dto.getQuote() >= 0) {
                TopicComment comment = commentMapper.selectOne(Wrappers.<TopicComment>query()
                        .eq("id", dto.getQuote()).orderByAsc("time"));
                if (comment != null) {
                    JSONObject object = JSONObject.parseObject(comment.getContent());
                    StringBuilder builder = new StringBuilder();
                    this.shortContent(object.getJSONArray("ops"), builder, ignore -> {});
                    vo.setQuote(builder.toString());
                } else {
                    vo.setQuote("该评论已被删除");
                }
            }
            CommentVO.User user = new CommentVO.User();
            if (anonymous) {
                user.setId(dto.getUid());
                user.setUsername("匿名用户" + finalMap.getOrDefault(dto.getUid(), 0));
                user.setAvatar(null);
            } else {
                this.fillUserDetailsByPrivacy(user, dto.getUid());
            }
            vo.setUser(user);
            return vo;
        }).toList();
    }

    @Override
    public void deleteComment(int id, int uid) {
        commentMapper.delete(Wrappers.<TopicComment>query().eq("id", id).eq("uid", uid));
    }

    @Override
    public void deleteTopic(int id) {
        baseMapper.deleteById(id);
        cacheUtils.deleteCachePattern(Const.FORUM_TOPIC_PREVIEW_CACHE + "*");
        baseMapper.deleteTopicCollect(id);
    }

    @Override
    public void setTopicTop(int tid, boolean top) {
        baseMapper.update(null, Wrappers.<Topic>update()
                .eq("id", tid)
                .set("top", top)
        );
    }

    private boolean hasInteract(int tid, int uid, String type) {
        String key = tid + ":" + uid;
        if(template.opsForHash().hasKey(type, key)) {
            return Boolean.parseBoolean(template.opsForHash().entries(type).get(key).toString());
        }
        return baseMapper.userInteractCount(tid, uid, type) > 0;
    }

    private final Map<String, Boolean> state = new HashMap<>();
    ScheduledExecutorService service = Executors.newScheduledThreadPool(2);
    private void saveInteractSchedule(String type) {
        if(!state.getOrDefault(type, false)) {
            state.put(type, true);
            service.schedule(() -> {
                this.saveInteract(type);
                state.put(type, false);
            }, 3, TimeUnit.SECONDS);
        }
    }

    private void saveInteract(String type) {
        synchronized (type.intern()) {
            List<Interact> check = new LinkedList<>();
            List<Interact> uncheck = new LinkedList<>();
            template.opsForHash().entries(type).forEach((k, v) -> {
                if(Boolean.parseBoolean(v.toString())) {
                    check.add(Interact.parseInteract(k.toString(), type));
                } else {
                    uncheck.add(Interact.parseInteract(k.toString(), type));
                }
            });
            if(!check.isEmpty()) {
                baseMapper.addInteract(check, type);
            }
            if(!uncheck.isEmpty()) {
                baseMapper.deleteInteract(uncheck, type);
            }
            template.delete(type);
        }
    }

    // 把用户信息复制到目标对象，但尊重用户的隐私设置
    private <T> T fillUserDetailsByPrivacy(T target, int uid) {
        AccountDetails details = accountDetailsMapper.selectById(uid);
        Account account = accountMapper.selectById(uid);
        AccountPrivacy accountPrivacy = accountPrivacyMapper.selectById(uid);
        String[] ignores = accountPrivacy != null ? accountPrivacy.hiddenFields() : new String[0];
        // 复制属性，但跳过 ignores 里的字段
        if(account != null)
            BeanUtils.copyProperties(account, target, ignores);
        if(details != null)
            BeanUtils.copyProperties(details, target, ignores);
        // 返回填充好的对象
        return target;
    }

    // 将帖子实体转换为预览视图对象，预览对象包含：帖子基本信息、作者信息（根据隐私设置）、点赞数、收藏数、预览文本（纯文本，最多300字）和预览图片列表
    private TopicPreviewVO resolveToPreview(Topic topic) {
        TopicPreviewVO vo = new TopicPreviewVO();
        if(topic.getType() == 4) {
            // 对于匿名分类（type=4）的帖子，不查询用户的真实信息，而是使用"匿名用户"作为作者名，显示系统默认头像
            vo.setUsername("匿名用户");
            vo.setAvatar(null);
        } else {
            BeanUtils.copyProperties(accountMapper.selectById(topic.getUid()), vo);
        }
        BeanUtils.copyProperties(topic, vo);
        vo.setLike(baseMapper.interactCount(topic.getId(), "like"));
        vo.setCollect(baseMapper.interactCount(topic.getId(), "collect"));
        List<String> images = new ArrayList<>();
        StringBuilder previewText = new StringBuilder();
        if(topic.getContent() != null) {
            JSONArray ops = JSONObject.parseObject(topic.getContent()).getJSONArray("ops");
            this.shortContent(ops, previewText, obj -> images.add(obj.toString()));
        }
        vo.setText(previewText.length() > 300 ? previewText.substring(0, 300) : previewText.toString());
        vo.setImages(images);
        return vo;
    }

    private void shortContent(JSONArray ops, StringBuilder previewText, Consumer<Object> imageHandler) {
        for (Object op : ops) {
            Object insert = JSONObject.from(op).get("insert");
            if(insert instanceof String text) {
                if(previewText.length() > 300) continue;
                previewText.append(text);
            } else if(insert instanceof Map<?, ?> map) {
                Optional.ofNullable(map.get("image"))
                        .ifPresent(imageHandler);
            }
        }
    }

    private boolean textLimitCheck(JSONObject object, int max) {
        if (object == null) {
            return false;
        }
        long length = 0;
        for (Object op : object.getJSONArray("ops")) {
            Object insert = JSONObject.from(op).get("insert");
            if (insert instanceof String text) {
                length += text.length();
            }
            if(length > max) return false;
        }
        return true;
    }
}
