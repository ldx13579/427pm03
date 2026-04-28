import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login, getUserInfo, register as registerApi } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))
  const role = ref(localStorage.getItem('role') || '')

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => role.value === 'ADMIN')

  function setToken(newToken) {
    token.value = newToken
    if (newToken) {
      localStorage.setItem('token', newToken)
    } else {
      localStorage.removeItem('token')
    }
  }

  function setUserInfo(info) {
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
  }

  function setRole(newRole) {
    role.value = newRole
    if (newRole) {
      localStorage.setItem('role', newRole)
    } else {
      localStorage.removeItem('role')
    }
  }

  async function doLogin(loginData) {
    const res = await login(loginData)
    if (res.code === 200) {
      setToken(res.data.token)
      setUserInfo(res.data)
      setRole(res.data.role)
      return true
    }
    return false
  }

  async function doRegister(registerData) {
    const res = await registerApi(registerData)
    return res.code === 200
  }

  async function fetchUserInfo() {
    if (!token.value) return
    try {
      const res = await getUserInfo()
      if (res.code === 200) {
        setUserInfo(res.data)
      }
    } catch (e) {
      console.error('获取用户信息失败', e)
    }
  }

  function logout() {
    setToken('')
    setUserInfo({})
    setRole('')
  }

  return {
    token,
    userInfo,
    role,
    isLoggedIn,
    isAdmin,
    setToken,
    setUserInfo,
    setRole,
    doLogin,
    doRegister,
    fetchUserInfo,
    logout
  }
})
