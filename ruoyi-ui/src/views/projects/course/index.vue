<template>
  <div class="app-container">
    <el-form
      ref="queryForm"
      :model="queryParams"
      size="small"
      :inline="true"
      v-show="showSearch"
      label-width="80px"
    >
      <el-form-item label="课程" prop="courseName">
        <query-autocomplete
          v-model="queryParams.courseName"
          :fetcher="listCourse"
          query-field="courseName"
          label-field="courseName"
          :extra-fields="['className', 'roomName']"
          placeholder="请输入课程名称"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="教室" prop="roomId">
        <el-select v-model="queryParams.roomId" placeholder="请选择教室" clearable filterable>
          <el-option
            v-for="room in roomOptions"
            :key="room.roomId"
            :label="room.roomName"
            :value="room.roomId"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="班级" prop="classId">
        <el-select v-model="queryParams.classId" placeholder="请选择班级" clearable filterable>
          <el-option
            v-for="item in classOptions"
            :key="item.classId"
            :label="item.className"
            :value="item.classId"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="启用" value="1" />
          <el-option label="停用" value="0" />
        </el-select>
      </el-form-item>
      <el-form-item label="日期" prop="courseDate">
        <el-date-picker
          v-model="queryParams.courseDate"
          type="date"
          value-format="yyyy-MM-dd"
          placeholder="请选择上课日期"
          clearable
          style="width: 180px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['projects:course:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['projects:course:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['projects:course:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['projects:course:export']">导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-position" size="mini" @click="handlePushNow" v-hasPermi="['projects:course:list']">立即推送</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="courseList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="ID" align="center" prop="courseId" width="130" />
      <el-table-column label="课程" align="center" prop="courseName" min-width="220" show-overflow-tooltip />
      <el-table-column label="教室" align="center" prop="roomName" width="120" />
      <el-table-column label="班级" align="center" prop="className" min-width="180" show-overflow-tooltip />
      <el-table-column label="讲师" align="center" prop="teacherName" min-width="180" show-overflow-tooltip />
      <el-table-column label="开始时间" align="center" prop="startTime" width="170" />
      <el-table-column label="结束时间" align="center" prop="endTime" width="170" />
      <el-table-column label="状态" align="center" prop="status" width="90">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === '1' ? 'success' : 'info'">
            {{ scope.row.status === '1' ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="230">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-user" @click="handleBind(scope.row)" v-hasPermi="['projects:course:edit']">学员</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['projects:course:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['projects:course:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <el-dialog :title="title" :visible.sync="open" width="900px" append-to-body destroy-on-close :close-on-click-modal="false" @close="handleCourseDialogClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="课程" prop="courseName">
          <el-input v-model="form.courseName" placeholder="请输入课程名称" />
        </el-form-item>
        <el-form-item v-if="form.teachMode !== 'GROUP'" label="教室" prop="roomId">
          <el-select v-model="form.roomId" placeholder="请选择教室" filterable style="width: 100%">
            <el-option
              v-for="room in roomOptions"
              :key="room.roomId"
              :label="formatRoom(room)"
              :value="room.roomId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="上课方式" prop="teachMode">
          <el-radio-group v-model="form.teachMode" @change="handleTeachModeChange">
            <el-radio label="CLASS">全班一起上课</el-radio>
            <el-radio label="GROUP">分组上课</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="班级" prop="classId">
          <el-select v-model="form.classId" placeholder="请选择班级" clearable filterable style="width: 100%" @change="loadStudents">
            <el-option
              v-for="item in classOptions"
              :key="item.classId"
              :label="item.className"
              :value="item.classId"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.teachMode === 'GROUP'" label="小组教室">
          <el-alert
            v-if="!groupOptions.length"
            title="当前班级还没有小组信息，请先在 bus_student 维护 group_code / group_name"
            type="warning"
            :closable="false"
            show-icon
            style="margin-bottom: 8px"
          />
          <div v-else>
            <div class="group-room-actions">
              <el-button size="mini" icon="el-icon-plus" @click="addGroupRoomRow">添加小组</el-button>
              <el-button size="mini" icon="el-icon-close" @click="clearGroupRoomRows">清空小组</el-button>
            </div>
            <el-table :data="form.groupRoomList" size="mini" border>
              <el-table-column label="小组教室" min-width="210">
                <template slot-scope="scope">
                  <el-select v-model="scope.row.roomId" placeholder="请选择教室" filterable clearable style="width: 100%">
                    <el-option
                      v-for="room in roomOptions"
                      :key="room.roomId"
                      :label="formatRoom(room)"
                      :value="room.roomId"
                    />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="上课小组成员" min-width="210">
                <template slot-scope="scope">
                  <el-select v-model="scope.row.groupId" placeholder="请选择小组" filterable clearable style="width: 100%" @change="value => handleGroupChange(scope.row, value)">
                    <el-option
                      v-for="group in groupOptions"
                      :key="group.groupId"
                      :label="formatGroup(group)"
                      :value="group.groupId"
                    />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="上课老师" min-width="210">
                <template slot-scope="scope">
                  <el-select v-model="scope.row.teacherId" placeholder="请选择老师" filterable clearable style="width: 100%" @change="value => handleGroupTeacherChange(scope.row, value)">
                    <el-option
                      v-for="teacher in teacherOptions"
                      :key="teacher.teacherId"
                      :label="teacher.teacherName"
                      :value="teacher.teacherId"
                    />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="70" align="center">
                <template slot-scope="scope">
                  <el-button type="text" icon="el-icon-delete" @click="removeGroupRoomRow(scope.$index)" />
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
        <el-form-item v-if="form.teachMode !== 'GROUP' && isExternalMultiTeacherCourse" label="授课人">
          <el-input :value="form.teacherName" disabled />
        </el-form-item>
        <el-form-item v-if="form.teachMode !== 'GROUP' && !isExternalMultiTeacherCourse" label="讲师" prop="teacherId">
          <el-select v-model="form.teacherId" placeholder="请选择讲师" clearable filterable style="width: 100%">
            <el-option
              v-for="item in teacherOptions"
              :key="item.teacherId"
              :label="item.teacherName"
              :value="item.teacherId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-col :span="11">
            <el-form-item prop="startTime">
              <el-date-picker v-model="form.startTime" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="请选择开始时间" style="width: 100%" @change="reloadFormStudentsByTime" />
            </el-form-item>
          </el-col>
          <el-col class="line" :span="2">-</el-col>
          <el-col :span="11">
            <el-form-item prop="endTime">
              <el-date-picker v-model="form.endTime" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="请选择结束时间" style="width: 100%" @change="reloadFormStudentsByTime" />
            </el-form-item>
          </el-col>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio label="1">启用</el-radio>
            <el-radio label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.teachMode !== 'GROUP'" label="学员">
          <div class="student-actions">
            <el-button size="mini" icon="el-icon-check" @click="selectAllStudents">全选可用</el-button>
            <el-select v-model="formQuickGroupId" size="mini" clearable filterable placeholder="按小组选择" class="student-group-select" @change="selectStudentsByGroup">
              <el-option
                v-for="group in groupOptions"
                :key="group.groupId"
                :label="formatGroup(group)"
                :value="group.groupId"
              />
            </el-select>
            <el-button size="mini" icon="el-icon-close" @click="clearStudents">清空选择</el-button>
            <span class="student-tip">不选则默认绑定当前时间段可用学员</span>
          </div>
          <div v-if="formSelectedGroups.length" class="selected-group-tags">
            <span class="selected-group-label">已选小组</span>
            <el-tag
              v-for="group in formSelectedGroups"
              :key="group.groupId"
              size="mini"
              closable
              @close="removeSelectedGroup(group.groupId)"
            >
              {{ group.groupName }}（{{ group.studentCount }}人）
            </el-tag>
          </div>
          <el-input
            v-model="formStudentKeyword"
            size="small"
            clearable
            prefix-icon="el-icon-search"
            placeholder="按学员姓名或小组搜索"
            class="student-search-input"
          />
          <div class="student-select-wrap" :class="{ 'is-selected': (form.studentIds || []).length }">
            <el-select v-model="form.studentIds" multiple filterable collapse-tags placeholder="请选择学员" style="width: 100%">
              <el-option
                v-for="item in filteredStudentOptions"
                :key="item.studentId"
                :label="formatStudentOption(item)"
                :value="item.studentId"
              >
                <span>{{ item.studentName }}</span>
                <span class="student-option-group">{{ item.groupName || item.groupCode || '未分组' }}</span>
              </el-option>
            </el-select>
            <span v-if="(form.studentIds || []).length" class="student-selected-summary">
              已选 {{ (form.studentIds || []).length }} 人</span>
          </div>
          <el-alert
            v-if="busyStudentOptions.length"
            :title="`当前时间段已有 ${busyStudentOptions.length} 名学员被其他课程占用，已从可选名单中排除`"
            type="warning"
            :closable="false"
            show-icon
            class="student-busy-alert"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="cancel">取消</el-button>
      </div>
    </el-dialog>

    <el-dialog title="绑定学员" :visible.sync="bindOpen" width="960px" append-to-body destroy-on-close :close-on-click-modal="false" @close="resetBindDialog">
      <el-form label-width="100px">
        <el-form-item label="课程">
          <el-input v-model="bindForm.courseName" disabled />
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="bindForm.classId" placeholder="请选择班级" clearable filterable style="width: 100%" @change="loadBindStudents">
            <el-option
              v-for="item in classOptions"
              :key="item.classId"
              :label="item.className"
              :value="item.classId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="学员">
          <div class="bind-student-layout">
            <div class="bind-student-panel">
              <div class="bind-panel-title">本节课学员（{{ (bindForm.studentIds || []).length }}人）</div>
              <el-input
                v-model="bindSelectedKeyword"
                size="small"
                clearable
                prefix-icon="el-icon-search"
                placeholder="按姓名或小组搜索"
                class="bind-search-input"
              />
              <el-table :data="filteredBindSelectedStudents" size="mini" border height="260">
                <el-table-column prop="studentName" label="姓名" min-width="120" />
                <el-table-column prop="groupName" label="小组" min-width="120" show-overflow-tooltip />
                <el-table-column label="操作" width="70" align="center">
                  <template slot-scope="scope">
                    <el-button type="text" icon="el-icon-delete" @click="removeBindStudent(scope.row.studentId)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div class="bind-student-panel">
              <div class="bind-panel-title">可添加学员（{{ bindAvailableStudents.length }}人）</div>
              <div class="student-actions">
                <el-button size="mini" icon="el-icon-check" @click="selectAllBindStudents">全选可添加</el-button>
                <el-select v-model="bindQuickGroupId" size="mini" clearable filterable placeholder="按小组选择" class="student-group-select" @change="selectBindStudentsByGroup">
                  <el-option
                    v-for="group in bindGroupOptions"
                    :key="group.groupId"
                    :label="formatGroup(group)"
                    :value="group.groupId"
                  />
                </el-select>
                <el-button size="mini" icon="el-icon-close" @click="clearBindStudents">清空</el-button>
              </div>
              <div v-if="bindSelectedGroups.length" class="selected-group-tags">
                <span class="selected-group-label">已选小组</span>
                <el-tag
                  v-for="group in bindSelectedGroups"
                  :key="group.groupId"
                  size="mini"
                  closable
                  @close="removeBindSelectedGroup(group.groupId)"
                >
                  {{ group.groupName }}（{{ group.studentCount }}人）
                </el-tag>
              </div>
              <el-input
                v-model="bindAvailableKeyword"
                size="small"
                clearable
                prefix-icon="el-icon-search"
                placeholder="按姓名或小组搜索"
                class="bind-search-input"
              />
              <div class="student-select-wrap" :class="{ 'is-selected': bindPendingStudentIds.length }">
                <el-select v-model="bindPendingStudentIds" multiple filterable collapse-tags placeholder="请选择要添加的学员" style="width: 100%">
                  <el-option
                    v-for="item in filteredBindAvailableStudents"
                    :key="item.studentId"
                    :label="formatStudentOption(item)"
                    :value="item.studentId"
                  >
                    <span>{{ item.studentName }}</span>
                    <span class="student-option-group">{{ item.groupName || item.groupCode || '未分组' }}</span>
                  </el-option>
                </el-select>
                <span v-if="bindPendingStudentIds.length" class="student-selected-summary">
                  已选 {{ bindPendingStudentIds.length }} 人</span>
              </div>
              <el-button type="primary" plain size="mini" icon="el-icon-plus" class="bind-add-button" @click="addPendingBindStudents">添加到本节课</el-button>
              <el-alert
                v-if="bindBusyStudentOptions.length"
                :title="`当前时间段已有 ${bindBusyStudentOptions.length} 名学员被其他课程占用，不能添加`"
                type="warning"
                :closable="false"
                show-icon
                class="student-busy-alert"
              />
            </div>
          </div>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitBind">确定</el-button>
        <el-button @click="bindOpen = false">取消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  addCourse,
  bindCourseStudents,
  courseOptions,
  delCourse,
  getCourse,
  listCourse,
  pushCourseNow,
  updateCourse
} from "@/api/projects/course"
import QueryAutocomplete from "@/components/QueryAutocomplete"

export default {
  name: "Course",
  components: { QueryAutocomplete },
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      courseList: [],
      roomOptions: [],
      teacherOptions: [],
      classOptions: [],
      studentOptions: [],
      busyStudentOptions: [],
      groupOptions: [],
      bindStudentOptions: [],
      bindBusyStudentOptions: [],
      bindPendingStudentIds: [],
      formQuickGroupId: null,
      bindQuickGroupId: null,
      formStudentKeyword: "",
      bindSelectedKeyword: "",
      bindAvailableKeyword: "",
      formSelectedGroups: [],
      bindSelectedGroups: [],
      title: "",
      open: false,
      bindOpen: false,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        courseName: null,
        roomId: null,
        classId: null,
        status: null,
        courseDate: null
      },
      form: {
        teachMode: "CLASS",
        teacherName: null,
        studentIds: []
      },
      bindForm: {
        studentIds: []
      },
      rules: {
        courseName: [{ required: true, message: "请输入课程名称", trigger: "blur" }],
        startTime: [{ required: true, message: "请选择开始时间", trigger: "change" }],
        endTime: [{ required: true, message: "请选择结束时间", trigger: "change" }]
      }
    }
  },
  computed: {
    filteredStudentOptions() {
      return this.filterStudents(this.studentOptions, this.formStudentKeyword)
    },
    bindAllStudentOptions() {
      const map = {}
      ;(this.bindStudentOptions || []).forEach(item => {
        map[item.studentId] = item
      })
      ;(this.bindForm.boundStudents || []).forEach(item => {
        map[item.studentId] = item
      })
      return Object.values(map)
    },
    bindSelectedStudents() {
      const ids = this.bindForm.studentIds || []
      return ids.map(id => this.bindAllStudentOptions.find(item => item.studentId === id) || { studentId: id, studentName: id })
    },
    filteredBindSelectedStudents() {
      return this.filterStudents(this.bindSelectedStudents, this.bindSelectedKeyword)
    },
    bindAvailableStudents() {
      const selected = new Set(this.bindForm.studentIds || [])
      return (this.bindStudentOptions || []).filter(item => !selected.has(item.studentId))
    },
    filteredBindAvailableStudents() {
      return this.filterStudents(this.bindAvailableStudents, this.bindAvailableKeyword)
    },
    isExternalMultiTeacherCourse() {
      return this.form
        && this.form.teachMode !== "GROUP"
        && typeof this.form.teacherName === "string"
        && this.form.teacherName.indexOf(" / ") >= 0
        && typeof this.form.remark === "string"
        && this.form.remark.indexOf("externalTeachers=") >= 0
    },
    bindGroupOptions() {
      return this.buildGroupsFromStudents(this.bindAvailableStudents)
    }
  },
  created() {
    this.refreshPage()
  },
  activated() {
    this.refreshPage()
  },
  methods: {
    listCourse,
    refreshPage() {
      this.loadOptions()
      this.getList()
    },
    formatRoom(room) {
      return room.roomCode ? `${room.roomName} (${room.roomCode})` : room.roomName
    },
    formatGroup(group) {
      const name = group.groupName || group.groupCode
      return group.studentCount ? `${name}（${group.studentCount}人）` : name
    },
    formatStudentOption(student) {
      const groupName = student.groupName || student.groupCode
      return groupName ? `${student.studentName} ${groupName}` : student.studentName
    },
    filterStudents(students, keyword) {
      const text = (keyword || "").trim().toLowerCase()
      if (!text) {
        return students || []
      }
      return (students || []).filter(item => {
        return [item.studentName, item.groupName, item.groupCode]
          .some(value => String(value || "").toLowerCase().includes(text))
      })
    },
    findGroupMeta(groupId, groups, students) {
      const group = (groups || []).find(item => item.groupId === groupId)
      const groupStudents = (students || []).filter(item => item.groupId === groupId)
      return {
        groupId,
        groupCode: group && group.groupCode,
        groupName: group && group.groupName ? group.groupName : (groupStudents[0] && (groupStudents[0].groupName || groupStudents[0].groupCode)) || groupId,
        studentCount: groupStudents.length || (group && group.studentCount) || 0
      }
    },
    removeGroupTag(list, groupId) {
      return (list || []).filter(item => item.groupId !== groupId)
    },
    upsertGroupTag(list, group) {
      return this.removeGroupTag(list, group.groupId).concat(group)
    },
    buildGroupsFromStudents(students) {
      const groupMap = {}
      ;(students || []).forEach(student => {
        if (!student || !student.groupId) return
        if (!groupMap[student.groupId]) {
          groupMap[student.groupId] = {
            groupId: student.groupId,
            groupCode: student.groupCode,
            groupName: student.groupName || student.groupCode,
            studentCount: 0
          }
        }
        groupMap[student.groupId].studentCount += 1
      })
      return Object.values(groupMap).sort((a, b) => String(a.groupCode).localeCompare(String(b.groupCode)))
    },
    buildOptionQuery(classId, source) {
      const data = source || this.form
      const query = classId ? { classId } : {}
      if (data.courseId) query.courseId = data.courseId
      if (data.startTime) query.startTime = data.startTime
      if (data.endTime) query.endTime = data.endTime
      return query
    },
    loadOptions(classId) {
      return courseOptions(this.buildOptionQuery(classId)).then(response => {
        const data = response.data || {}
        this.roomOptions = data.rooms || []
        this.teacherOptions = data.teachers || []
        this.classOptions = data.classes || []
        if (classId) {
          this.studentOptions = data.students || []
          this.busyStudentOptions = data.busyStudents || []
          this.groupOptions = data.groups && data.groups.length
            ? data.groups
            : this.buildGroupsFromStudents(this.studentOptions)
          this.keepAvailableFormStudents()
          if (this.form.teachMode === "GROUP") {
            this.syncGroupRoomList()
          }
        }
      })
    },
    loadStudents(classId) {
      this.studentOptions = []
      this.groupOptions = []
      this.form.studentIds = []
      this.form.groupRoomList = []
      this.formQuickGroupId = null
      this.formStudentKeyword = ""
      this.formSelectedGroups = []
      if (classId) {
        this.loadOptions(classId)
      }
    },
    reloadFormStudentsByTime() {
      if (this.form.classId) {
        this.loadOptions(this.form.classId)
      }
    },
    keepAvailableFormStudents() {
      if (!this.form.studentIds || !this.form.studentIds.length || !this.studentOptions.length) {
        return
      }
      const available = new Set(this.studentOptions.map(item => item.studentId))
      this.form.studentIds = this.form.studentIds.filter(studentId => available.has(studentId))
    },
    rebuildSelectedGroupsFromStudents() {
      if (this.form.teachMode === "GROUP" || !this.form.studentIds || !this.form.studentIds.length) {
        this.formSelectedGroups = []
        return
      }
      const selectedIds = new Set(this.form.studentIds)
      const groups = (this.groupOptions && this.groupOptions.length)
        ? this.groupOptions
        : this.buildGroupsFromStudents(this.studentOptions)
      this.formSelectedGroups = groups.reduce((list, group) => {
        const groupStudents = this.studentOptions.filter(item => item.groupId === group.groupId)
        if (groupStudents.length && groupStudents.every(item => selectedIds.has(item.studentId))) {
          list.push(this.findGroupMeta(group.groupId, this.groupOptions, this.studentOptions))
        }
        return list
      }, [])
    },
    handleTeachModeChange() {
      if (this.form.teachMode === "GROUP") {
        this.form.studentIds = []
        if (this.form.classId) {
          this.loadOptions(this.form.classId)
        }
      } else {
        this.form.groupRoomList = []
        this.form.groupRoomConfig = ""
      }
    },
    parseGroupRoomConfig(value) {
      if (!value) return []
      if (Array.isArray(value)) return value
      try {
        return JSON.parse(value)
      } catch (e) {
        return []
      }
    },
    syncGroupRoomList(existing) {
      const oldList = existing || this.form.groupRoomList || []
      const configList = oldList.filter(item => item && (item.groupId || item.groupCode))
      if (!configList.length) {
        this.form.groupRoomList = [this.createGroupRoomRow()]
        return
      }
      this.form.groupRoomList = configList.map(item => {
        const group = this.groupOptions.find(option => item.groupId ? option.groupId === item.groupId : option.groupCode === item.groupCode) || {}
        return {
          groupId: item.groupId || group.groupId || null,
          groupCode: item.groupCode || group.groupCode,
          groupName: item.groupName || group.groupName,
          studentCount: item.studentCount || group.studentCount,
          roomId: item.roomId || null,
          teacherId: item.teacherId || null,
          teacherName: item.teacherName || this.findTeacherName(item.teacherId)
        }
      })
    },
    createGroupRoomRow() {
      return {
        groupId: null,
        groupCode: null,
        groupName: null,
        studentCount: 0,
        roomId: null,
        teacherId: null,
        teacherName: null
      }
    },
    addGroupRoomRow() {
      this.form.groupRoomList.push(this.createGroupRoomRow())
    },
    removeGroupRoomRow(index) {
      this.form.groupRoomList.splice(index, 1)
      if (!this.form.groupRoomList.length) {
        this.addGroupRoomRow()
      }
    },
    clearGroupRoomRows() {
      this.form.groupRoomList = [this.createGroupRoomRow()]
    },
    handleGroupChange(row, groupId) {
      const group = this.groupOptions.find(item => item.groupId === groupId)
      row.groupCode = group ? group.groupCode : null
      row.groupName = group ? group.groupName : null
      row.studentCount = group ? group.studentCount : 0
    },
    findTeacherName(teacherId) {
      const teacher = this.teacherOptions.find(item => item.teacherId === teacherId)
      return teacher ? teacher.teacherName : null
    },
    handleGroupTeacherChange(row, teacherId) {
      row.teacherName = this.findTeacherName(teacherId)
    },
    buildSubmitForm() {
      const data = Object.assign({}, this.form)
      if (data.teachMode === "GROUP") {
        const configs = (data.groupRoomList || [])
          .filter(item => item.groupId && item.roomId && item.teacherId)
          .map(item => ({
            groupId: item.groupId,
            groupCode: item.groupCode,
            groupName: item.groupName,
            roomId: item.roomId,
            teacherId: item.teacherId,
            teacherName: item.teacherName || this.findTeacherName(item.teacherId)
          }))
        data.groupRoomConfig = JSON.stringify(configs)
        data.roomId = configs.length > 0 ? configs[0].roomId : data.roomId
        data.teacherId = configs.length > 0 ? configs[0].teacherId : data.teacherId
        data.studentIds = []
      } else {
        data.teachMode = "CLASS"
        data.groupRoomConfig = ""
      }
      delete data.groupRoomList
      return data
    },
    validateTeachMode() {
      if (this.form.teachMode === "GROUP") {
        if (!this.form.classId) {
          this.$modal.msgWarning("请先选择班级")
          return false
        }
        if (!this.groupOptions.length) {
          this.$modal.msgWarning("当前班级还没有小组信息")
          return false
        }
        const configs = (this.form.groupRoomList || []).filter(item => item.groupId || item.roomId || item.teacherId)
        if (!configs.length) {
          this.$modal.msgWarning("请至少添加一个上课小组")
          return false
        }
        const duplicateGroups = configs
          .map(item => item.groupId)
          .filter((groupId, index, list) => groupId && list.indexOf(groupId) !== index)
        if (duplicateGroups.length) {
          this.$modal.msgWarning("同一个小组不能重复配置")
          return false
        }
        const missing = configs.some(item => !item.groupId || !item.roomId || !item.teacherId)
        if (missing) {
          this.$modal.msgWarning("请为每一行选择小组教室、上课小组成员和上课老师")
          return false
        }
        return true
      }
      if (!this.form.roomId) {
        this.$modal.msgWarning("请选择教室")
        return false
      }
      return true
    },
    loadBindStudents(classId) {
      this.bindStudentOptions = []
      this.bindBusyStudentOptions = []
      this.bindPendingStudentIds = []
      this.bindQuickGroupId = null
      this.bindAvailableKeyword = ""
      this.bindSelectedKeyword = ""
      this.bindSelectedGroups = []
      if (classId) {
        courseOptions(this.buildOptionQuery(classId, this.bindForm)).then(response => {
          const data = response.data || {}
          this.bindStudentOptions = data.students || []
          this.bindBusyStudentOptions = data.busyStudents || []
          const boundStudents = data.boundStudents || []
          this.bindForm = Object.assign({}, this.bindForm, {
            boundStudents,
            studentIds: boundStudents.map(item => item.studentId)
          })
        })
      }
    },
    selectAllStudents() {
      if (!this.form.classId) {
        this.$modal.msgWarning("请先选择班级")
        return
      }
      if (this.studentOptions.length === 0) {
        this.loadOptions(this.form.classId).then(() => {
          this.form.studentIds = this.studentOptions.map(item => item.studentId)
        })
        return
      }
      this.form.studentIds = this.studentOptions.map(item => item.studentId)
    },
    selectStudentsByGroup(groupId) {
      if (!groupId) return
      const oldIds = this.form.studentIds || []
      const groupIds = this.studentOptions
        .filter(item => item.groupId === groupId)
        .map(item => item.studentId)
      this.form.studentIds = Array.from(new Set(oldIds.concat(groupIds)))
      this.formSelectedGroups = this.upsertGroupTag(
        this.formSelectedGroups,
        this.findGroupMeta(groupId, this.groupOptions, this.studentOptions)
      )
      this.formQuickGroupId = null
    },
    removeSelectedGroup(groupId) {
      const groupIds = this.studentOptions
        .filter(item => item.groupId === groupId)
        .map(item => item.studentId)
      this.form.studentIds = (this.form.studentIds || []).filter(studentId => !groupIds.includes(studentId))
      this.formSelectedGroups = this.removeGroupTag(this.formSelectedGroups, groupId)
    },
    clearStudents() {
      this.form.studentIds = []
      this.formSelectedGroups = []
    },
    selectAllBindStudents() {
      if (!this.bindForm.classId) {
        this.$modal.msgWarning("请先选择班级")
        return
      }
      if (this.bindStudentOptions.length === 0) {
        courseOptions(this.buildOptionQuery(this.bindForm.classId, this.bindForm)).then(response => {
          this.bindStudentOptions = (response.data || {}).students || []
          this.bindPendingStudentIds = this.bindAvailableStudents.map(item => item.studentId)
        })
        return
      }
      this.bindPendingStudentIds = this.bindAvailableStudents.map(item => item.studentId)
    },
    selectBindStudentsByGroup(groupId) {
      if (!groupId) return
      const groupIds = this.bindAvailableStudents
        .filter(item => item.groupId === groupId)
        .map(item => item.studentId)
      this.bindPendingStudentIds = Array.from(new Set(this.bindPendingStudentIds.concat(groupIds)))
      this.bindSelectedGroups = this.upsertGroupTag(
        this.bindSelectedGroups,
        this.findGroupMeta(groupId, this.bindGroupOptions, this.bindAvailableStudents)
      )
      this.bindQuickGroupId = null
    },
    removeBindSelectedGroup(groupId) {
      const groupIds = this.bindAvailableStudents
        .filter(item => item.groupId === groupId)
        .map(item => item.studentId)
      this.bindPendingStudentIds = this.bindPendingStudentIds.filter(studentId => !groupIds.includes(studentId))
      this.bindSelectedGroups = this.removeGroupTag(this.bindSelectedGroups, groupId)
    },
    addPendingBindStudents() {
      if (!this.bindPendingStudentIds.length) {
        this.$modal.msgWarning("请先选择要添加的学员")
        return
      }
      this.bindForm.studentIds = Array.from(new Set((this.bindForm.studentIds || []).concat(this.bindPendingStudentIds)))
      this.bindPendingStudentIds = []
      this.bindSelectedGroups = []
    },
    removeBindStudent(studentId) {
      this.bindForm.studentIds = (this.bindForm.studentIds || []).filter(id => id !== studentId)
    },
    clearBindStudents() {
      this.bindPendingStudentIds = []
      this.bindSelectedGroups = []
    },
    getList() {
      this.loading = true
      listCourse(this.queryParams).then(response => {
        this.courseList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    cancel() {
      this.open = false
    },
    reset() {
      this.form = {
        courseId: null,
        courseName: null,
        teacherId: null,
        teacherName: null,
        classId: null,
        roomId: null,
        teachMode: "CLASS",
        groupRoomConfig: "",
        groupRoomList: [],
        startTime: null,
        endTime: null,
        status: "1",
        studentIds: [],
        remark: null
      }
      this.studentOptions = []
      this.busyStudentOptions = []
      this.groupOptions = []
      this.formQuickGroupId = null
      this.formStudentKeyword = ""
      this.formSelectedGroups = []
      this.$nextTick(() => {
        if (this.$refs.form) {
          this.$refs.form.clearValidate()
        }
      })
    },    handleCourseDialogClose() {
      this.reset()
    },
    resetBindDialog() {
      this.bindForm = {
        studentIds: [],
        boundStudents: []
      }
      this.bindStudentOptions = []
      this.bindBusyStudentOptions = []
      this.bindPendingStudentIds = []
      this.bindQuickGroupId = null
      this.bindSelectedKeyword = ""
      this.bindAvailableKeyword = ""
      this.bindSelectedGroups = []
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.courseId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "新增课程"
    },
    handleUpdate(row) {
      this.reset()
      const courseId = row && row.courseId ? row.courseId : this.ids[0]
      if (!courseId) {
        this.$modal.msgWarning("请选择要修改的课程")
        return
      }
      getCourse(courseId).then(response => {
        const data = Object.assign({ studentIds: [], teachMode: "CLASS", groupRoomList: [] }, response.data)
        const groupRoomList = this.parseGroupRoomConfig(data.groupRoomConfig)
        this.form = Object.assign(data, { groupRoomList })
        const openDialog = () => {
          if (this.form.teachMode === "GROUP") {
            this.syncGroupRoomList(groupRoomList)
          }
          this.open = true
          this.title = "修改课程"
        }
        if (this.form.classId) {
          this.loadOptions(this.form.classId).then(() => {
            this.rebuildSelectedGroupsFromStudents()
            openDialog()
          }).catch(openDialog)
        } else {
          openDialog()
        }
      }).catch(() => {})
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (!valid) return
        if (!this.validateTeachMode()) return
        const data = this.buildSubmitForm()
        const request = data.courseId != null ? updateCourse(data) : addCourse(data)
        request.then(() => {
          this.$modal.msgSuccess("保存成功，已推送到在线设备")
          this.open = false
          this.getList()
        })
      })
    },
    handleBind(row) {
      this.bindForm = {
        courseId: row.courseId,
        courseName: row.courseName,
        classId: row.classId,
        startTime: row.startTime,
        endTime: row.endTime,
        studentIds: [],
        boundStudents: [],
        explicitStudentIds: true
      }
      this.bindStudentOptions = []
      if (row.classId) {
        this.loadBindStudents(row.classId)
      }
      this.bindOpen = true
    },
    submitBind() {
      if (this.bindPendingStudentIds.length) {
        this.addPendingBindStudents()
      }
      bindCourseStudents(this.bindForm).then(() => {
        this.$modal.msgSuccess("学员绑定成功，座位已生成")
        this.bindOpen = false
        this.getList()
      })
    },
    handleDelete(row) {
      const courseIds = row.courseId || this.ids
      this.$modal.confirm(`是否确认删除课程编号为 "${courseIds}" 的数据项？`).then(function() {
        return delCourse(courseIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    handleExport() {
      this.download("projects/courseManage/export", {
        ...this.queryParams
      }, `course_${new Date().getTime()}.xlsx`)
    },
    handlePushNow() {
      pushCourseNow().then(response => {
        const data = response.data || {}
        this.$modal.msgSuccess(`推送完成：在线 ${data.onlineCount || 0} 台，成功推送 ${data.pushedCount || 0} 台`)
      })
    }
  }
}
</script>

<style scoped>
.student-actions {
  margin-bottom: 8px;
}

.group-room-actions {
  margin-bottom: 8px;
}

.student-tip {
  margin-left: 10px;
  color: #909399;
  font-size: 12px;
}

.student-group-select {
  width: 150px;
  margin-left: 8px;
}

.selected-group-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin: 0 0 8px;
}

.selected-group-label {
  color: #606266;
  font-size: 12px;
}

.student-search-input,
.bind-search-input {
  margin-bottom: 8px;
}

.student-option-group {
  float: right;
  color: #909399;
  font-size: 12px;
}

.student-busy-alert {
  margin-top: 8px;
}

.student-select-wrap {
  position: relative;
}

.student-select-wrap.is-selected ::v-deep .el-select__tags {
  opacity: 0;
  pointer-events: none;
}

.student-selected-summary {
  position: absolute;
  left: 14px;
  top: 50%;
  z-index: 2;
  color: #606266;
  line-height: 1;
  pointer-events: none;
  transform: translateY(-50%);
}

.bind-student-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 14px;
}

.bind-student-panel {
  min-width: 0;
}

.bind-panel-title {
  margin-bottom: 8px;
  color: #303133;
  font-weight: 600;
}

.bind-add-button {
  margin-top: 8px;
}
</style>




