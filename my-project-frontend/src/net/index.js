// 前端网络请求封装,统一处理HTTP请求
// 登录成功后，把JWT放进localStorage，以后每次去调用API接口，都访问localStorage

import axios from "axios";
import {ElMessage} from "element-plus";
import router from "@/router";

const authItemName = "authorize"

// 构造 Authorization: Bearer xxx 请求头，请求时自动携带Token
const accessHeader = () => {
    return {
        'Authorization': `Bearer ${takeAccessToken()?.token}`
    }
}

const defaultError = (error) => {
    console.error(error)
    const status = error.response.status
    if (status === 429) {
        ElMessage.error(error.response.data.message)
    } else {
        ElMessage.error('发生了一些错误，请联系管理员')
    }
}

const defaultFailure = (message, status, url) => {
    console.warn(`请求地址: ${url}, 状态码: ${status}, 错误信息: ${message}`)
    ElMessage.warning(message)
}

// 读取 token，同时检查过期时间，过期则自动清除
function takeAccessToken() {
    const str = localStorage.getItem(authItemName) || sessionStorage.getItem(authItemName);
    if(!str) return null
    const authObj = JSON.parse(str)
    if(new Date(authObj.expire) <= new Date()) {
        deleteAccessToken()
        ElMessage.warning("登录状态已过期，请重新登录！")
        return null
    }
    return authObj
}

// 存储 token，勾选"记住我"存 localStorage，否则存 sessionStorage |
function storeAccessToken(remember, token, expire, role){
    const authObj = { token, expire, role }
    const str = JSON.stringify(authObj)
    if(remember)
        localStorage.setItem(authItemName, str) // 永久存储
    else
        sessionStorage.setItem(authItemName, str)
}

// 删除 token，可选跳转到登录页
function deleteAccessToken(redirect = false) {
    localStorage.removeItem(authItemName)
    sessionStorage.removeItem(authItemName)
    if(redirect) {
        router.push({ name: 'welcome-login' })
    }
}

// 内部请求函数，统一处理响应结果，成功调用 success，失败调用 failure，发生错误调用 error
function internalPost(url, data, headers, success, failure, error = defaultError){
    axios.post(url, data, { headers: headers }).then(({data}) => {
        if(data.code === 200) {
            success(data.data)
        } else if(data.code === 401) {
            failure(data.message)
            deleteAccessToken(true)
        } else {
            failure(data.message, data.code, url)
        }
    }).catch(err => error(err))
}

// GET 请求版本，其他同上
function internalGet(url, headers, success, failure, error = defaultError){
    axios.get(url, { headers: headers }).then(({data}) => {
        if(data.code === 200) {
            success(data.data)
        } else if(data.code === 401) {
            failure(data.message)
            deleteAccessToken(true)
        } else {
            failure(data.message, data.code, url)
        }
    }).catch(err => error(err))
}

// 登录函数
function login(username, password, remember, success, failure = defaultFailure){
    internalPost('/api/auth/login', {
        username: username,
        password: password
    }, {
        'Content-Type': 'application/x-www-form-urlencoded'
    }, (data) => {
        storeAccessToken(remember, data.token, data.expire, data.role) // 存储令牌
        ElMessage.success(`登录成功，欢迎 ${data.username} 来到校园互动交流平台`)
        success(data)
    }, failure)
}

// 公开的 POST 请求函数，自动携带 Authorization 头
function post(url, data, success, failure = defaultFailure) {
    internalPost(url, data, accessHeader() , success, failure)
}

// 公开的 POST 请求函数，返回原生 fetch Promise，适用于需要自定义处理非JSON响应的情况，如文件上传下载等
function fetchPost(url, data) {
    return fetch(axios.defaults.baseURL + url, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${takeAccessToken()?.token}`
        },
        body: JSON.stringify(data)
    })
}

// 退出登录函数，调用后会删除本地存储的 token，并可选跳转到登录页
function logout(success, failure = defaultFailure){
    get('/api/auth/logout', () => {
        deleteAccessToken()
        ElMessage.success(`退出登录成功，欢迎您再次使用`)
        success()
    }, failure)
}

// 公开的 GET 请求函数，自动携带 Authorization 头
function get(url, success, failure = defaultFailure) {
    internalGet(url, accessHeader(), success, failure)
}

function isUnauthorized() {
    return !takeAccessToken()
}

function isRoleAdmin() {
    return takeAccessToken()?.role === 'admin'
}

export { post, get, login, logout, isUnauthorized, isRoleAdmin, accessHeader, fetchPost }
