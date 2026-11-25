import { defineStore } from "pinia";
import axios from "axios";

// 全局状态管理，存储用户信息和论坛信息，登录成功后从后端获取并存储。同时提供一些辅助方法，如根据 ID 查找论坛类型和获取用户头像 URL。
export const useStore = defineStore('general', {
    state:() => {
        return {
            user: {
                id: -1,
                username:'',
                email:'',
                role:'',
                avatar: null,
                registerTime:null
            },
            forum: {
                types: []
            }
        }
    }, getters: {
        avatarUrl() {
            if(this.user.avatar){
                return `${axios.defaults.baseURL}/images${this.user.avatar}`
            } else
                return '/户山香澄校服.png'
        }
    }, actions: {
        findTypeById(id) {
            for (let type of this.forum.types) {
                if(type.id === id)
                    return type
            }
        },
        avatarUserUrl(avatar) {
            if(avatar){
                return `${axios.defaults.baseURL}/images${avatar}`
            } else
                return '/户山香澄校服.png'
        }
    }
})